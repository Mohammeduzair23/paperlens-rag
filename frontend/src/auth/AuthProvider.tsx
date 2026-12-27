import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { authApi } from '../api/authApi'
import { setUnauthorizedHandler } from '../api/http'
import { AuthContext, type AuthContextValue } from './authContext'
import { parseJwt } from './jwt'
import { clearToken, getToken, setToken } from './tokenStorage'

const SESSION_EXPIRED = 'Your session has expired. Please sign in again.'

/** Restores a saved token on page load, dropping it if it has already expired. */
function readSavedToken(): string | null {
  const token = getToken()
  if (!token) {
    return null
  }
  const claims = parseJwt(token)
  if (!claims || claims.exp * 1000 <= Date.now()) {
    clearToken()
    return null
  }
  return token
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setTokenState] = useState<string | null>(readSavedToken)
  const [notice, setNotice] = useState<string | null>(null)

  const logout = useCallback((message?: string) => {
    clearToken()
    setTokenState(null)
    setNotice(message ?? null)
  }, [])

  const startSession = useCallback((newToken: string) => {
    setToken(newToken)
    setTokenState(newToken)
    setNotice(null)
  }, [])

  const login = useCallback(
    async (email: string, password: string) => startSession((await authApi.login(email, password)).token),
    [startSession],
  )

  const register = useCallback(
    async (email: string, password: string) => startSession((await authApi.register(email, password)).token),
    [startSession],
  )

  // Any 401 from a protected endpoint means the token is no longer valid.
  useEffect(() => {
    setUnauthorizedHandler(() => logout(SESSION_EXPIRED))
    return () => setUnauthorizedHandler(null)
  }, [logout])

  // Sign out automatically at the moment the token expires.
  useEffect(() => {
    const claims = token ? parseJwt(token) : null
    if (!claims) {
      return
    }
    const timer = window.setTimeout(() => logout(SESSION_EXPIRED), Math.max(claims.exp * 1000 - Date.now(), 0))
    return () => window.clearTimeout(timer)
  }, [token, logout])

  const value = useMemo<AuthContextValue>(
    () => ({
      email: token ? (parseJwt(token)?.email ?? null) : null,
      isAuthenticated: token !== null,
      notice,
      login,
      register,
      logout,
    }),
    [token, notice, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}