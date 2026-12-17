import { useRef, useState, type DragEvent } from 'react'
import { CircleAlert, CircleCheck, FileText, LoaderCircle, Upload } from 'lucide-react'
import { toApiError } from '../api/errors'
import { uploadDocument } from '../api/documentApi'
import { ACCEPTED_EXTENSIONS, MAX_UPLOAD_BYTES } from '../config'

interface UploadedDocument {
  filename: string
  chunks: number
}

interface UploadingState {
  filename: string
  percent: number
}

function validateFile(file: File): string | null {
  const name = file.name.toLowerCase()
  if (!ACCEPTED_EXTENSIONS.some((extension) => name.endsWith(extension))) {
    return `${file.name}: only ${ACCEPTED_EXTENSIONS.join(' and ')} files are supported.`
  }
  if (file.size === 0) {
    return `${file.name} is empty.`
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    return `${file.name} is larger than ${MAX_UPLOAD_BYTES / 1024 / 1024} MB.`
  }
  return null
}

export function DocumentsPanel() {
  const [documents, setDocuments] = useState<UploadedDocument[]>([])
  const [uploading, setUploading] = useState<UploadingState | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [dragging, setDragging] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)

  async function uploadFiles(files: FileList | null) {
    if (!files || files.length === 0 || uploading) {
      return
    }
    setError(null)
    for (const file of Array.from(files)) {
      const problem = validateFile(file)
      if (problem) {
        setError(problem)
        continue
      }
      setUploading({ filename: file.name, percent: 0 })
      try {
        const result = await uploadDocument(file, (percent) => setUploading({ filename: file.name, percent }))
        // The backend replaces a re-uploaded file, so mirror that here instead of listing it twice.
        setDocuments((current) => [result, ...current.filter((doc) => doc.filename !== result.filename)])
      } catch (e) {
        setError(`${file.name}: ${toApiError(e).message}`)
      }
    }
    setUploading(null)
    if (inputRef.current) {
      inputRef.current.value = '' // allow picking the same file again
    }
  }

  function handleDrop(event: DragEvent<HTMLDivElement>) {
    event.preventDefault()
    setDragging(false)
    void uploadFiles(event.dataTransfer.files)
  }

  const indexing = uploading !== null && uploading.percent >= 100

  return (
    <section className="flex h-full flex-col" aria-label="Documents">
      <div className="p-4 pb-3">
        <h2 className="text-sm font-semibold tracking-wide text-slate-500 uppercase dark:text-slate-400">Documents</h2>

        <div
          onDragOver={(e) => {
            e.preventDefault()
            setDragging(true)
          }}
          onDragLeave={() => setDragging(false)}
          onDrop={handleDrop}
          className={`mt-3 rounded-xl border-2 border-dashed p-5 text-center transition ${
            dragging
              ? 'border-indigo-500 bg-indigo-50 dark:bg-indigo-950/40'
              : 'border-slate-300 bg-slate-50 dark:border-slate-700 dark:bg-slate-950/40'
          }`}
        >
          {uploading ? (
            <div role="status" aria-live="polite">
              <LoaderCircle className="mx-auto size-6 animate-spin text-indigo-600 dark:text-indigo-400" />
              <p className="mt-2 truncate text-sm font-medium">{uploading.filename}</p>
              <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                <div
                  className={`h-full rounded-full bg-indigo-600 transition-all dark:bg-indigo-500 ${
                    indexing ? 'w-full animate-pulse' : ''
                  }`}
                  style={indexing ? undefined : { width: `${uploading.percent}%` }}
                />
              </div>
              <p className="mt-2 text-xs text-slate-500 dark:text-slate-400">
                {indexing ? 'Indexing… large files can take a minute' : `Uploading ${uploading.percent}%`}
              </p>
            </div>
          ) : (
            <>
              <Upload className="mx-auto size-6 text-slate-400" />
              <p className="mt-2 text-sm font-medium">Drop files here</p>
              <p className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                PDF or TXT, up to {MAX_UPLOAD_BYTES / 1024 / 1024} MB
              </p>
              <button
                type="button"
                onClick={() => inputRef.current?.click()}
                className="mt-3 rounded-lg bg-indigo-600 px-3.5 py-1.5 text-sm font-medium text-white transition hover:bg-indigo-500"
              >
                Choose files
              </button>
            </>
          )}
          <input
            ref={inputRef}
            type="file"
            multiple
            accept={ACCEPTED_EXTENSIONS.join(',')}
            onChange={(e) => void uploadFiles(e.target.files)}
            className="hidden"
          />
        </div>

        {error && (
          <p
            role="alert"
            className="mt-3 flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700 dark:border-red-900/60 dark:bg-red-950/40 dark:text-red-300"
          >
            <CircleAlert className="mt-0.5 size-4 shrink-0" />
            {error}
          </p>
        )}
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto px-4 pb-4">
        <h3 className="mb-2 text-xs font-medium text-slate-500 dark:text-slate-400">Uploaded this session</h3>
        {documents.length === 0 ? (
          <p className="text-sm text-slate-500 dark:text-slate-400">
            Nothing yet. Documents you upload earlier stay searchable even after a reload.
          </p>
        ) : (
          <ul className="space-y-2">
            {documents.map((doc) => (
              <li
                key={doc.filename}
                className="flex items-center gap-3 rounded-lg border border-slate-200 bg-white p-3 dark:border-slate-800 dark:bg-slate-950/40"
              >
                <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-indigo-50 text-indigo-600 dark:bg-indigo-950/60 dark:text-indigo-300">
                  <FileText className="size-4" />
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-medium" title={doc.filename}>
                    {doc.filename}
                  </p>
                  <p className="text-xs text-slate-500 dark:text-slate-400">
                    {doc.chunks} {doc.chunks === 1 ? 'chunk' : 'chunks'} indexed
                  </p>
                </div>
                <CircleCheck className="size-4 shrink-0 text-emerald-500" aria-label="Indexed" />
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  )
}