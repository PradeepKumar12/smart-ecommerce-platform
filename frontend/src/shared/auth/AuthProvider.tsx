import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { getCurrentUser, login as loginRequest, register, type RegisterRequest } from '../api/auth'
import { getErrorMessage } from '../api/client'
import type { AuthResponse, UserResponse } from '../types'
import { AuthContext, type AuthSession } from './AuthContext'

function getStoredSession(): AuthSession | null {
  const token = sessionStorage.getItem('ecommerce.accessToken')
  const email = sessionStorage.getItem('ecommerce.email')
  const role = sessionStorage.getItem('ecommerce.role')
  if (!token || !email || !role) {
    sessionStorage.removeItem('ecommerce.accessToken')
    sessionStorage.removeItem('ecommerce.email')
    sessionStorage.removeItem('ecommerce.role')
    return null
  }

  return {
    token,
    email,
    role,
  }
}

function storeSession(auth: AuthResponse): AuthSession {
  const session = { token: auth.token, email: auth.email, role: auth.role }
  sessionStorage.setItem('ecommerce.accessToken', session.token)
  sessionStorage.setItem('ecommerce.email', session.email)
  sessionStorage.setItem('ecommerce.role', session.role)
  return session
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthSession | null>(getStoredSession)
  const [currentUser, setCurrentUser] = useState<UserResponse | null>(null)
  const [userLoading, setUserLoading] = useState(session !== null)
  const [userError, setUserError] = useState('')

  const signIn = useCallback(async (email: string, password: string) => {
    const auth = await loginRequest(email, password)
    setCurrentUser(null)
    setUserError('')
    setUserLoading(true)
    setSession(storeSession(auth))
  }, [])

  const signOut = useCallback(() => {
    sessionStorage.removeItem('ecommerce.accessToken')
    sessionStorage.removeItem('ecommerce.email')
    sessionStorage.removeItem('ecommerce.role')
    setSession(null)
    setCurrentUser(null)
    setUserLoading(false)
    setUserError('')
  }, [])

  const signUp = useCallback((request: RegisterRequest) => register(request), [])

  const refreshUser = useCallback(async () => {
    if (!session) return
    setUserLoading(true)
    setUserError('')
    try {
      const user = await getCurrentUser()
      if (sessionStorage.getItem('ecommerce.accessToken') === session.token) setCurrentUser(user)
    } catch (error) {
      if (sessionStorage.getItem('ecommerce.accessToken') === session.token) {
        setUserError(getErrorMessage(error, 'Your profile could not be loaded.'))
      }
    } finally {
      if (sessionStorage.getItem('ecommerce.accessToken') === session.token) setUserLoading(false)
    }
  }, [session])

  useEffect(() => {
    if (!session) return
    let active = true
    getCurrentUser()
      .then((user) => {
        if (active && sessionStorage.getItem('ecommerce.accessToken') === session.token) setCurrentUser(user)
      })
      .catch((error: unknown) => {
        if (active && sessionStorage.getItem('ecommerce.accessToken') === session.token) {
          setUserError(getErrorMessage(error, 'Your profile could not be loaded.'))
        }
      })
      .finally(() => {
        if (active && sessionStorage.getItem('ecommerce.accessToken') === session.token) setUserLoading(false)
      })
    return () => { active = false }
  }, [session])

  useEffect(() => {
    window.addEventListener('ecommerce:session-expired', signOut)
    return () => window.removeEventListener('ecommerce:session-expired', signOut)
  }, [signOut])

  const value = useMemo(() => ({
    session, currentUser, userLoading, userError, signIn, signUp, signOut, refreshUser,
  }), [session, currentUser, userLoading, userError, signIn, signUp, signOut, refreshUser])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
