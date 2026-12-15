import { createContext } from 'react'

export interface AuthSession {
  token: string
  email: string
  role: string
}

export interface AuthContextValue {
  session: AuthSession | null
  signIn: (email: string, password: string) => Promise<void>
  signOut: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
