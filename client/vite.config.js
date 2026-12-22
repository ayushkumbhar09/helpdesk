import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [react()],
  server: {
    // In development, API calls are passed to Spring Boot, so no CORS setup is needed.
    proxy: { '/api': 'http://localhost:8080' },
  },
});
