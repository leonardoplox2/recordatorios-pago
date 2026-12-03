import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],   // Tailwind 4 funciona como plugin de Vite (sin tailwind.config.js)
})