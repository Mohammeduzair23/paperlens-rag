import { getToken } from '../auth/tokenStorage'
import { API_BASE_URL } from '../config'
import type { AskResponse, ProblemDetail, StreamToken } from '../types/api'
import { ApiError, isAbortError, messageFromProblem, NETWORK_ERROR_MESSAGE, unwrap } from './errors'
import { http, notifyUnauthorized } from './http'
import { readSseStream } from './sse'

/** Structured answer: the whole reply as JSON with citations. */
export function askQuestion(question: string, signal?: AbortSignal): Promise<AskResponse> {
  return unwrap(http.post<AskResponse>('/api/rag/ask', { question }, { signal }))
}

export interface StreamHandlers {
  onToken: (text: string) => void
  onCitations: (citations: string[]) => void
}

/**
 * Streamed answer over Server-Sent Events. Uses fetch (not Axios) because browsers only expose
 * a readable response body through fetch. Rejects with an AbortError when `signal` is aborted.
 */
export async function streamAnswer(question: string, handlers: StreamHandlers, signal: AbortSignal): Promise<void> {
  let response: Response
  try {
    response = await fetch(`${API_BASE_URL}/api/rag/ask/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        // Asking for JSON too means a failure before streaming starts still arrives as a readable error body.
        Accept: 'text/event-stream, application/json',
        Authorization: `Bearer ${getToken() ?? ''}`,
      },
      body: JSON.stringify({ question }),
      signal,
    })
  } catch (error) {
    throw isAbortError(error) ? error : new ApiError(NETWORK_ERROR_MESSAGE)
  }

  if (!response.ok) {
    if (response.status === 401) {
      notifyUnauthorized()
    }
    const problem = (await response.json().catch(() => null)) as ProblemDetail | null
    throw new ApiError(messageFromProblem(response.status, problem), response.status)
  }
  if (!response.body) {
    throw new ApiError('The server did not return a stream.')
  }

  await readSseStream(response.body, ({ event, data }) => {
    switch (event) {
      case 'token':
        handlers.onToken((JSON.parse(data) as StreamToken).text)
        break
      case 'citations':
        handlers.onCitations(JSON.parse(data) as string[])
        break
      case 'error':
        throw new ApiError(data)
    }
  })
}