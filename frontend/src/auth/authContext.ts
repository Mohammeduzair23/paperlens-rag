import { createContext, useContext } from 'react'

export interface AuthContextValue {
  /** Email of the signed-in user, or null when signed out. */
  email: string | null
  isAuthenticated: boolean
  /** Why the user was signed out (e.g. session expired), shown on the sign-in page. */
  notice: string | null
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string) => Promise<void>
  logout: (notice?: string) => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used inside <AuthProvider>')
  }
  return context
}