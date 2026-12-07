import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    host: 'localhost',
    port: 5173,
    // fail instead of moving to 5174: Google only accepts the exact redirect uri registered for :5173
    strictPort: true,
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})
