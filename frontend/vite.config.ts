import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import react from '@vitejs/plugin-react'

/**
 * Vite 工程配置。
 *
 * <p>双框架共存：.vue 交给 @vitejs/plugin-vue，.tsx 交给 @vitejs/plugin-react，
 * React 代码统一放在 src/components/timeline-react 下，保持零 Vue 依赖。</p>
 */
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const proxyTarget = env.VITE_PROXY_TARGET || 'http://localhost:8080'

  return {
    plugins: [
      vue(),
      // 只把 .tsx 交给 React 插件处理，避免干扰 Vue SFC 与普通 .ts 文件的编译链路
      react({ include: [/\.tsx$/] })
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      }
    },
    server: {
      host: '0.0.0.0',
      port: 5173,
      open: false,
      // 开发期代理后端：/api/** 直连 Spring Boot，前端无需关心跨域
      proxy: {
        '/api': {
          target: proxyTarget,
          changeOrigin: true
        }
      }
    },
    build: {
      outDir: 'dist',
      sourcemap: false,
      chunkSizeWarningLimit: 1200
    }
  }
})
