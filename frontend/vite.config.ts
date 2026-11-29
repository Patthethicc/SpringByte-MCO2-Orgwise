import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// nginx proxies /api to the gateway in Docker. The dev server provides the same
// relative path for local runs.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    host: true,
    proxy: { '/api': 'http://localhost:8080' },
  },
});
