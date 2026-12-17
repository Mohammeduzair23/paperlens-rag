/** Base URL of the Spring Boot backend. Override with VITE_API_BASE_URL (see .env.example). */
export const API_BASE_URL: string = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

/** Local models can be slow, so requests get a generous timeout (matches the backend's read timeout scale). */
export const REQUEST_TIMEOUT_MS = 5 * 60 * 1000

/** Mirrors the backend's validation rules, so users get instant feedback. */
export const MAX_QUESTION_LENGTH = 1000
export const MIN_PASSWORD_LENGTH = 8
export const MAX_PASSWORD_LENGTH = 72
export const MAX_UPLOAD_BYTES = 20 * 1024 * 1024
export const ACCEPTED_EXTENSIONS = ['.pdf', '.txt'] as const