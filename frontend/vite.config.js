import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// Vite + Vitest share one config. The dev server proxies /api to the
// Spring Boot backend so the frontend can use relative URLs.
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 3001,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      // social sign-in (Spring Security OAuth2 endpoints)
      '/oauth2': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          echarts: ['echarts'],
          vendor: ['vue', 'vue-router', 'pinia', 'axios', 'element-plus', 'vuedraggable']
        }
      }
    }
  },
  test: {
    environment: 'jsdom',
    globals: true
  }
})
