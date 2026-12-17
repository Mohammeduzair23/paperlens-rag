import { CircleAlert, FileText, Sparkles } from 'lucide-react'
import type { ChatMessage } from '../hooks/useChat'

export function MessageBubble({ message }: { message: ChatMessage }) {
  if (message.role === 'user') {
    return (
      <div className="flex justify-end">
        <p className="max-w-[85%] rounded-2xl rounded-br-md bg-indigo-600 px-4 py-2.5 text-sm break-words whitespace-pre-wrap text-white shadow-sm">
          {message.content}
        </p>
      </div>
    )
  }

  const streaming = message.status === 'streaming'

  return (
    <div className="flex gap-3">
      <span className="grid size-8 shrink-0 place-items-center rounded-full bg-gradient-to-br from-indigo-500 to-violet-600 text-white shadow-sm">
        <Sparkles className="size-4" />
      </span>

      <div className="min-w-0 flex-1 pt-0.5">
        {message.content ? (
          <p className="text-sm leading-relaxed break-words whitespace-pre-wrap">
            {message.content}
            {streaming && (
              <span className="ml-0.5 inline-block h-4 w-0.5 animate-pulse bg-current align-middle" aria-hidden="true" />
            )}
          </p>
        ) : (
          streaming && (
            <div className="flex items-center gap-1 py-2" role="status" aria-label="Thinking">
              {[0, 150, 300].map((delay) => (
                <span
                  key={delay}
                  className="size-1.5 animate-bounce rounded-full bg-slate-400"
                  style={{ animationDelay: `${delay}ms` }}
                />
              ))}
            </div>
          )
        )}

        {message.status === 'stopped' && (
          <p className="mt-1 text-xs text-slate-400">{message.content ? 'Stopped' : 'Stopped before an answer was generated'}</p>
        )}

        {message.error && (
          <p
            role="alert"
            className="mt-2 flex items-start gap-2 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700 dark:border-red-900/60 dark:bg-red-950/40 dark:text-red-300"
          >
            <CircleAlert className="mt-0.5 size-4 shrink-0" />
            {message.error}
          </p>
        )}

        {message.citations.length > 0 && (
          <div className="mt-3">
            <p className="mb-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">Sources</p>
            <ul className="flex flex-wrap gap-2">
              {message.citations.map((citation) => (
                <li
                  key={citation}
                  className="flex items-center gap-1.5 rounded-full border border-slate-200 bg-white px-2.5 py-1 text-xs text-slate-600 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300"
                >
                  <FileText className="size-3.5 text-indigo-500" />
                  {citation}
                </li>
              ))}
            </ul>
          </div>
        )}
      </div>
    </div>
  )
}