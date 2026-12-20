import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  build: {
    // The whole app is one JavaScript file (about 550 kB, 150 kB gzipped), which is fine for an internal tool.
    // Vite warns above 500 kB by default, so the limit is raised a little. Revisit with page-level
    // code splitting (React.lazy) if the file grows much bigger in later phases.
    chunkSizeWarningLimit: 800,
  },
})
