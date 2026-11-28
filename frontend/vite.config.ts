import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The SPA talks to the API gateway only. In Docker, VITE_API_BASE_URL=/api/v1 and nginx
// proxies /api to the gateway; locally it defaults to the gateway on port 8080.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    host: true,
  },
});
