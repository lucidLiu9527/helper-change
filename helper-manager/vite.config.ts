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
      // 默认仅监听本机，避免开发服务器暴露到局域网（配合 Vite 开发服务器
      // 类漏洞的缓解措施）。需要局域网调试时设置 VITE_DEV_HOST=0.0.0.0。
      host: env.VITE_DEV_HOST || '127.0.0.1',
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
                // milkdown/prosemirror 是重类继承的循环依赖图：
                // maxSize 再拆分会把基类与子类分进不同 chunk，导致运行时
                // "Class extends value undefined"，因此本组禁止 maxSize
                name: 'editor-runtime',
                test: /node_modules[\\/][^\\/]*(milkdown|prosemirror)/,
                priority: 4,
              },
              {
                name: 'markdown-runtime',
                test: /node_modules[\\/](markdown-it|katex)[\\/]/,
                priority: 4,
              },
              {
                // three.js 同为重类继承库，禁止 maxSize 拆分（与 editor-runtime 同理）
                name: 'preview-runtime',
                test: /node_modules[\\/][^\\/]*(vue3-sfc-loader|gsap|three)/,
                priority: 4,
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
