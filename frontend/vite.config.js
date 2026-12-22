import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Khi chạy "npm run dev", mọi yêu cầu /api được chuyển tới backend Spring Boot ở cổng 8080 (hoặc 8081 nếu chạy bằng docker compose)
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: { '/api': process.env.VITE_API_TARGET || 'http://localhost:8080' }
  }
});
