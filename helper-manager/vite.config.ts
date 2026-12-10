import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')

  return {
    base: '/helper-change/',
    plugins: [
      vue(),
      tailwindcss(),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      },
    },
    server: {
      host: '0.0.0.0',
      port: 3000,
      proxy: {
        '/api': {
          target: env.VITE_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true
        },
        '/image': {
          target: env.VITE_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true
        },
        '/public-files': {
          target: env.VITE_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true
        },
      }
    },
    build: {
      rolldownOptions: {
        output: {
          codeSplitting: {
            minSize: 20_000,
            groups: [
              {
                name: 'vue-core',
                test: /node_modules[\\/](vue|@vue|pinia|vue-router)[\\/]/,
                priority: 5,
              },
              {
                name: 'editor-runtime',
                test: /node_modules[\\/](@milkdown|prosemirror)[\\/]/,
                priority: 4,
                maxSize: 450_000,
              },
              {
                name: 'markdown-runtime',
                test: /node_modules[\\/](markdown-it|katex)[\\/]/,
                priority: 4,
              },
              {
                name: 'preview-runtime',
                test: /node_modules[\\/](vue3-sfc-loader|gsap|three)[\\/]/,
                priority: 4,
                maxSize: 450_000,
              },
              {
                name: 'ui-runtime',
                test: /node_modules[\\/](radix-vue|vue-sonner|lucide-vue-next)[\\/]/,
                priority: 3,
                maxSize: 450_000,
              },
              {
                name: 'vendor',
                test: /node_modules[\\/]/,
                priority: 1,
                maxSize: 450_000,
              },
            ],
          },
        },
      },
    },
  }
})
