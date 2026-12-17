/** Shapes of the backend's JSON payloads (see the Spring Boot DTO records). */

export interface AuthResponse {
  token: string
}

export interface UploadResponse {
  filename: string
  chunks: number
}

export interface AskResponse {
  answer: string
  citations: string[]
}

/** Payload of a "token" server-sent event. */
export interface StreamToken {
  text: string
}

/** RFC 7807 error body returned by the backend. */
export interface ProblemDetail {
  title?: string
  status?: number
  detail?: string
}