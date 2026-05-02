import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

/**
 * Vite configuration for dashboard.
 *
 * Dev server:  http://localhost:5173
 * API proxy:   /api  → http://localhost:8081  (agent-service)
 *              /mcp  → http://localhost:9080  (mcp-server, for audit SSE)
 *
 * The proxy avoids CORS preflight for /api calls by making them same-origin
 * from the browser's perspective.
 */
export default defineConfig({
  plugins: [react()],

  server: {
    port: 5173,
    proxy: {
      // All /api calls go to the Quarkus agent-service
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      },
      // /mcp/audit/stream SSE goes directly to Liberty mcp-server
      '/mcp': {
        target: 'http://localhost:9080',
        changeOrigin: true,
      },
    },
  },

  build: {
    // Output to dist/ (standard Vite default)
    outDir: 'dist',
    // Generate source maps for production debugging
    sourcemap: true,
  },
})
