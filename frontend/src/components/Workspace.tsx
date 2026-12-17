import { useState } from 'react'
import { useAuth } from '../auth/authContext'
import type { Theme } from '../hooks/useTheme'
import { ChatPanel } from './ChatPanel'
import { DocumentsPanel } from './DocumentsPanel'
import { Header } from './Header'

interface WorkspaceProps {
  theme: Theme
  onToggleTheme: () => void
}

export function Workspace({ theme, onToggleTheme }: WorkspaceProps) {
  const { email, logout } = useAuth()
  const [documentsOpen, setDocumentsOpen] = useState(false) // mobile drawer only

  return (
    <div className="flex h-dvh flex-col">
      <Header
        email={email}
        theme={theme}
        onToggleTheme={onToggleTheme}
        onOpenDocuments={() => setDocumentsOpen(true)}
        onLogout={() => logout()}
      />

      <div className="relative flex min-h-0 flex-1">
        {documentsOpen && (
          <button
            type="button"
            aria-label="Close documents"
            onClick={() => setDocumentsOpen(false)}
            className="fixed inset-0 z-20 bg-slate-900/40 lg:hidden"
          />
        )}

        {/* Stays mounted (only slid off-screen on mobile) so the upload list is not lost. */}
        <aside
          className={`fixed top-14 bottom-0 left-0 z-30 w-80 max-w-[85vw] border-r border-slate-200 bg-white transition-transform duration-200 lg:static lg:z-auto lg:max-w-none lg:translate-x-0 dark:border-slate-800 dark:bg-slate-900 ${
            documentsOpen ? 'translate-x-0' : '-translate-x-full'
          }`}
        >
          <DocumentsPanel />
        </aside>

        <main className="min-w-0 flex-1">
          <ChatPanel />
        </main>
      </div>
    </div>
  )
}