import { useAuth } from './auth/authContext'
import { AuthPage } from './components/AuthPage'
import { Workspace } from './components/Workspace'
import { useTheme } from './hooks/useTheme'

export default function App() {
  const { isAuthenticated } = useAuth()
  const { theme, toggle } = useTheme() // called here so the saved theme applies on the sign-in page too

  return isAuthenticated ? <Workspace theme={theme} onToggleTheme={toggle} /> : <AuthPage />
}