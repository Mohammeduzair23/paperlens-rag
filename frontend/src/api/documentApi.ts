import type { UploadResponse } from '../types/api'
import { unwrap } from './errors'
import { http } from './http'

/** Uploads one file. `onProgress` reports how much of the file has reached the server (0-100). */
export function uploadDocument(file: File, onProgress?: (percent: number) => void): Promise<UploadResponse> {
  const form = new FormData()
  form.append('file', file)
  return unwrap(
    http.post<UploadResponse>('/api/documents', form, {
      onUploadProgress: (event) => {
        if (event.total) {
          onProgress?.(Math.round((event.loaded / event.total) * 100))
        }
      },
    }),
  )
}