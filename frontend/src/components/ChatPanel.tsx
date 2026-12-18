import { useEffect, useRef, useState } from 'react'
import { MessageSquare, SquarePen } from 'lucide-react'
import { useChat } from '../hooks/useChat'
import { ChatInput } from './ChatInput'
import { MessageBubble } from './MessageBubble'

const SUGGESTIONS = [
  'Summarize the main points',
  'What are the key dates and deadlines?',
  'List the requirements mentioned',
]

export function ChatPanel() {
  const { messages, isBusy, send, stop, clear } = useChat()
  const [streaming, setStreaming] = useState(true)
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: isBusy ? 'auto' : 'smooth', block: 'end' })
  }, [messages, isBusy])

  function handleSend(question: string) {
    void send(question, streaming)
  }

  return (
    <section className="flex h-full flex-col" aria-label="Chat">
      <div className="flex h-12 shrink-0 items-center justify-between border-b border-slate-200 px-4 dark:border-slate-800">
        <h2 className="text-sm font-semibold">Chat</h2>
        <div className="flex items-center gap-4">
          <label className="flex cursor-pointer items-center gap-2 text-xs text-slate-500 select-none dark:text-slate-400">
            Stream answer
            <button
              type="button"
              role="switch"
              aria-checked={streaming}
              onClick={() => setStreaming((value) => !value)}
              disabled={isBusy}
              className={`relative h-5 w-9 rounded-full transition disabled:opacity-60 ${
                streaming ? 'bg-indigo-600' : 'bg-slate-300 dark:bg-slate-700'
              }`}
            >
              <span
                className={`absolute top-0.5 left-0.5 size-4 rounded-full bg-white shadow transition-transform ${
                  streaming ? 'translate-x-4' : ''
                }`}
              />
            </button>
          </label>
          <button
            type="button"
            onClick={clear}
            disabled={messages.length === 0}
            className="flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-xs font-medium text-slate-600 transition hover:bg-slate-100 disabled:opacity-40 disabled:hover:bg-transparent dark:text-slate-300 dark:hover:bg-slate-800"
          >
            <SquarePen className="size-3.5" />
            New chat
          </button>
        </div>
      </div>

      <div className="min-h-0 flex-1 overflow-y-auto" role="log" aria-live="polite">
        {messages.length === 0 ? (
          <div className="mx-auto flex h-full max-w-xl flex-col items-center justify-center px-6 text-center">
            <span className="grid size-14 place-items-center rounded-2xl bg-indigo-50 text-indigo-600 dark:bg-indigo-950/60 dark:text-indigo-300">
              <MessageSquare className="size-7" />
            </span>
            <h3 className="mt-5 text-xl font-semibold tracking-tight">Ask about your documents</h3>
            <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">
              Upload a PDF or text file, then ask a question. Answers come only from your documents and list their
              sources.
            </p>
            <div className="mt-6 flex flex-wrap justify-center gap-2">
              {SUGGESTIONS.map((suggestion) => (
                <button
                  key={suggestion}
                  type="button"
                  onClick={() => handleSend(suggestion)}
                  className="rounded-full border border-slate-200 bg-white px-3.5 py-1.5 text-sm text-slate-600 transition hover:border-indigo-300 hover:text-indigo-700 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-300 dark:hover:border-indigo-500 dark:hover:text-indigo-300"
                >
                  {suggestion}
                </button>
              ))}
            </div>
          </div>
        ) : (
          <div className="mx-auto max-w-3xl space-y-6 px-4 py-6">
            {messages.map((message) => (
              <MessageBubble key={message.id} message={message} />
            ))}
            <div ref={endRef} />
          </div>
        )}
      </div>

      <ChatInput busy={isBusy} onSend={handleSend} onStop={stop} />
    </section>
  )
}