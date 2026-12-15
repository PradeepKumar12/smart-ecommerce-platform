import { createContext } from 'react'
import type { RegisterRequest } from '../api/auth'
import type { UserResponse } from '../types'

export interface AuthSession {
  token: string
  email: string
  role: string
}

export interface AuthContextValue {
  session: AuthSession | null
  currentUser: UserResponse | null
  userLoading: boolean
  userError: string
  signIn: (email: string, password: string) => Promise<void>
  signUp: (request: RegisterRequest) => Promise<UserResponse>
  signOut: () => void
  refreshUser: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)
