import { useCallback, useRef, useState } from 'react'
import { askQuestion, streamAnswer } from '../api/ragApi'
import { isAbortError, toApiError } from '../api/errors'

export type MessageStatus = 'streaming' | 'done' | 'error' | 'stopped'

export interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  citations: string[]
  status: MessageStatus
  error: string | null
}

export function useChat() {
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [isBusy, setIsBusy] = useState(false)
  const abortRef = useRef<AbortController | null>(null)

  const patchMessage = useCallback((id: string, patch: (message: ChatMessage) => ChatMessage) => {
    setMessages((current) => current.map((message) => (message.id === id ? patch(message) : message)))
  }, [])

  const send = useCallback(
    async (question: string, stream: boolean) => {
      const assistantId = crypto.randomUUID()
      setMessages((current) => [
        ...current,
        { id: crypto.randomUUID(), role: 'user', content: question, citations: [], status: 'done', error: null },
        { id: assistantId, role: 'assistant', content: '', citations: [], status: 'streaming', error: null },
      ])
      setIsBusy(true)

      const controller = new AbortController()
      abortRef.current = controller
      try {
        if (stream) {
          await streamAnswer(
            question,
            {
              onToken: (text) => patchMessage(assistantId, (m) => ({ ...m, content: m.content + text })),
              onCitations: (citations) => patchMessage(assistantId, (m) => ({ ...m, citations })),
            },
            controller.signal,
          )
        } else {
          const { answer, citations } = await askQuestion(question, controller.signal)
          patchMessage(assistantId, (m) => ({ ...m, content: answer, citations }))
        }
        patchMessage(assistantId, (m) => ({ ...m, status: 'done' }))
      } catch (error) {
        if (isAbortError(error)) {
          patchMessage(assistantId, (m) => ({ ...m, status: 'stopped' }))
        } else {
          patchMessage(assistantId, (m) => ({ ...m, status: 'error', error: toApiError(error).message }))
        }
      } finally {
        abortRef.current = null
        setIsBusy(false)
      }
    },
    [patchMessage],
  )

  const stop = useCallback(() => abortRef.current?.abort(), [])

  const clear = useCallback(() => {
    abortRef.current?.abort()
    setMessages([])
  }, [])

  return { messages, isBusy, send, stop, clear }
}