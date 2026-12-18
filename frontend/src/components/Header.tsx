import { LogOut, Moon, PanelLeft, Sparkles, Sun } from 'lucide-react'
import type { Theme } from '../hooks/useTheme'

interface HeaderProps {
  email: string | null
  theme: Theme
  onToggleTheme: () => void
  onOpenDocuments: () => void
  onLogout: () => void
}

const iconButton =
  'grid size-9 place-items-center rounded-lg text-slate-500 transition hover:bg-slate-100 hover:text-slate-900 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-white'

export function Header({ email, theme, onToggleTheme, onOpenDocuments, onLogout }: HeaderProps) {
  return (
    <header className="flex h-14 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-4 dark:border-slate-800 dark:bg-slate-900">
      <div className="flex items-center gap-2">
        <button type="button" onClick={onOpenDocuments} aria-label="Open documents" className={`${iconButton} lg:hidden`}>
          <PanelLeft className="size-5" />
        </button>
        <span className="grid size-8 place-items-center rounded-lg bg-indigo-600 text-white">
          <Sparkles className="size-4" />
        </span>
        <span className="font-semibold tracking-tight">PaperLens</span>
      </div>

      <div className="flex items-center gap-1.5">
        <button
          type="button"
          onClick={onToggleTheme}
          aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
          className={iconButton}
        >
          {theme === 'dark' ? <Sun className="size-5" /> : <Moon className="size-5" />}
        </button>

        {email && (
          <span className="mx-1 hidden max-w-48 truncate rounded-full bg-slate-100 px-3 py-1 text-sm text-slate-600 sm:block dark:bg-slate-800 dark:text-slate-300">
            {email}
          </span>
        )}

        <button type="button" onClick={onLogout} aria-label="Sign out" title="Sign out" className={iconButton}>
          <LogOut className="size-5" />
        </button>
      </div>
    </header>
  )
}