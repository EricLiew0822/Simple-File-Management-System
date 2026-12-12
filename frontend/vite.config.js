import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue(), tailwindcss()],
  server: {
    // Must match APP_CORS_ORIGINS on the backend (default http://localhost:5173)
    port: 5173,
    strictPort: true,
  },
  test: {
    environment: 'node',
  },
})
