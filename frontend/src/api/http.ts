import axios from 'axios'
import { getToken } from '../auth/tokenStorage'
import { API_BASE_URL, REQUEST_TIMEOUT_MS } from '../config'

let unauthorizedHandler: (() => void) | null = null

/** The auth provider registers what should happen when the server rejects our token. */
export function setUnauthorizedHandler(handler: (() => void) | null): void {
  unauthorizedHandler = handler
}

export function notifyUnauthorized(): void {
  unauthorizedHandler?.()
}

export const http = axios.create({
  baseURL: API_BASE_URL,
  timeout: REQUEST_TIMEOUT_MS,
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    // A 401 on login/register means "wrong credentials", not "session expired".
    const isAuthEndpoint = axios.isAxiosError(error) && error.config?.url?.startsWith('/api/auth/')
    if (axios.isAxiosError(error) && error.response?.status === 401 && !isAuthEndpoint) {
      notifyUnauthorized()
    }
    return Promise.reject(error)
  },
)