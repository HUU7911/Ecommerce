import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
    server: {
        host: '0.0.0.0',
        port: 5173,
        strictPort: true,
        proxy: {
            '/api/v1/chat': {
                target: 'http://localhost:8080',
                configure: (proxy) => {
                    proxy.on('proxyReq', (req) => req.removeHeader('origin'))
                },
            },
        },
    },
})
