import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  // The backend only allows this origin by default (CORS), so fail instead of silently moving to another port.
  server: { port: 5173, strictPort: true },
})