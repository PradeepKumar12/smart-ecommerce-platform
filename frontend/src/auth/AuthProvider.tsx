import {
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { login as loginRequest } from '../api/auth'
import type { AuthResponse } from '../types'
import { AuthContext, type AuthSession } from './AuthContext'

function getStoredSession(): AuthSession | null {
  const token = sessionStorage.getItem('ecommerce.accessToken')
  const email = sessionStorage.getItem('ecommerce.email')
  if (!token || !email) return null

  return {
    token,
    email,
    role: sessionStorage.getItem('ecommerce.role') || 'CUSTOMER',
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

  const signIn = useCallback(async (email: string, password: string) => {
    const auth = await loginRequest(email, password)
    setSession(storeSession(auth))
  }, [])

  const signOut = useCallback(() => {
    sessionStorage.removeItem('ecommerce.accessToken')
    sessionStorage.removeItem('ecommerce.email')
    sessionStorage.removeItem('ecommerce.role')
    setSession(null)
  }, [])

  useEffect(() => {
    window.addEventListener('ecommerce:session-expired', signOut)
    return () => window.removeEventListener('ecommerce:session-expired', signOut)
  }, [signOut])

  const value = useMemo(() => ({ session, signIn, signOut }), [session, signIn, signOut])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
