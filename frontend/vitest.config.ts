import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'
import react from '@vitejs/plugin-react'

/**
 * 单元测试配置（Vitest）。
 *
 * <p>与 vite.config.ts 保持一致的编译链路：.vue 交给 plugin-vue，.tsx 交给 plugin-react，
 * 因此测试直接跑源码，无需额外的转译配置。测试环境使用 jsdom，覆盖 Element Plus 渲染
 * 与 React 时间轴挂载所需的 DOM 能力。</p>
 *
 * <p>覆盖率说明：Vitest 1.0 起官方移除了独立的 c8 provider，将 c8（V8 原生覆盖率采集）
 * 合并进内置的 v8 provider，因此这里使用 provider: 'v8'，采集原理与 c8 完全一致
 * （同为 V8 覆盖率 + v8-to-istanbul 转换），报告格式同样支持 html / lcov / text。</p>
 */
export default defineConfig({
  plugins: [
    vue(),
    // 与主工程一致：只把 .tsx 交给 React 插件，避免干扰 Vue SFC
    react({ include: [/\.tsx$/] })
  ],
  resolve: {
    alias: [
      {
        // Element Plus 按需样式入口统一替换为空模块，jsdom 下无需真实样式
        find: /^element-plus\/es\/components\/.*\/style\/css$/,
        replacement: fileURLToPath(new URL('./src/test/style-stub.ts', import.meta.url))
      },
      {
        // wangEditor 的全局样式同理
        find: /^@wangeditor\/editor\/dist\/css\/style\.css$/,
        replacement: fileURLToPath(new URL('./src/test/style-stub.ts', import.meta.url))
      },
      {
        find: '@',
        replacement: fileURLToPath(new URL('./src', import.meta.url))
      }
    ]
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.{test,spec}.{ts,tsx}'],
    // 每个用例结束后还原 vi.fn / vi.mock 的替身，避免用例之间相互污染
    restoreMocks: true,
    clearMocks: true,
    // Element Plus 必须内联编译：外部化时其 CJS 依赖（async-validator）经 Node 原生 ESM 互操作
    // 拿到的是非构造函数，表单校验会静默失效（校验永远通过）
    server: {
      deps: {
        inline: ['element-plus']
      }
    },
    // 覆盖率阈值对齐课程要求：行覆盖 ≥50%，函数覆盖 ≥50%
    coverage: {
      provider: 'v8',
      reporter: ['text', 'html', 'lcov', 'json-summary'],
      reportsDirectory: './coverage',
      include: [
        'src/utils/**/*.ts',
        'src/stores/**/*.ts',
        'src/components/**/*.{ts,tsx,vue}',
        'src/views/auth/Login.vue'
      ],
      exclude: ['src/**/*.d.ts', 'src/types/**', 'src/test/**', 'src/**/__tests__/**', 'src/components/react/history-timeline.css'],
      thresholds: {
        lines: 50,
        functions: 50
      }
    }
  }
})
