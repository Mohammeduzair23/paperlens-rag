import type { AuthResponse } from '../types/api'
import { unwrap } from './errors'
import { http } from './http'

export const authApi = {
  login: (email: string, password: string) =>
    unwrap(http.post<AuthResponse>('/api/auth/login', { email, password })),

  register: (email: string, password: string) =>
    unwrap(http.post<AuthResponse>('/api/auth/register', { email, password })),
}