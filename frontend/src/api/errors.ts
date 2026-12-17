import axios, { type AxiosResponse } from 'axios'
import type { ProblemDetail } from '../types/api'

export class ApiError extends Error {
  readonly status: number | undefined

  constructor(message: string, status?: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export const NETWORK_ERROR_MESSAGE = 'Cannot reach the server. Check that the backend is running.'

/** Picks the most useful text from an RFC 7807 body. */
export function messageFromProblem(status: number, problem: ProblemDetail | null | undefined): string {
  return problem?.detail ?? problem?.title ?? `Request failed (${status})`
}

/** True when a request was cancelled on purpose (Stop button, unmount). */
export function isAbortError(error: unknown): boolean {
  return error instanceof DOMException && error.name === 'AbortError'
}

export function toApiError(error: unknown): ApiError {
  if (error instanceof ApiError) {
    return error
  }
  if (axios.isAxiosError<ProblemDetail>(error)) {
    if (error.response) {
      return new ApiError(messageFromProblem(error.response.status, error.response.data), error.response.status)
    }
    if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      return new ApiError('The server took too long to respond.')
    }
    return new ApiError(NETWORK_ERROR_MESSAGE)
  }
  return new ApiError(error instanceof Error ? error.message : 'Something went wrong')
}

/** Resolves with the response body, or rejects with an ApiError (or an AbortError when cancelled). */
export async function unwrap<T>(request: Promise<AxiosResponse<T>>): Promise<T> {
  try {
    return (await request).data
  } catch (error) {
    if (axios.isCancel(error)) {
      throw new DOMException('The request was cancelled', 'AbortError')
    }
    throw toApiError(error)
  }
}