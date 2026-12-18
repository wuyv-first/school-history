import { config } from '@vue/test-utils'
import ElementPlus from 'element-plus'

/**
 * Vitest 全局初始化。
 *
 * <p>工程在 main.ts 中按需注册 Element Plus 组件，测试里无法复用该入口，
 * 因此这里统一安装完整版 Element Plus，保证 <code>el-*</code> 组件与 <code>v-loading</code>
 * 指令在 mount 时可正常解析。业务源码不做任何改动。</p>
 *
 * <p>jsdom 缺少若干浏览器 API（ResizeObserver / matchMedia 等），Element Plus 的表格、
 * 弹窗、下拉在挂载时会调用，这里补齐最小可用实现。</p>
 */

config.global.plugins = [ElementPlus]

/** ResizeObserver 最小实现：Element Plus 的表格 / 下拉依赖它观察尺寸 */
class ResizeObserverStub {
  observe(): void {
    // 测试环境无需真实观察尺寸
  }

  unobserve(): void {
    // 测试环境无需真实观察尺寸
  }

  disconnect(): void {
    // 测试环境无需真实观察尺寸
  }
}

if (!('ResizeObserver' in globalThis)) {
  Object.defineProperty(globalThis, 'ResizeObserver', {
    writable: true,
    configurable: true,
    value: ResizeObserverStub
  })
}

/** matchMedia 最小实现：主题 / 断点相关逻辑依赖 */
if (!window.matchMedia) {
  Object.defineProperty(window, 'matchMedia', {
    writable: true,
    configurable: true,
    value: (query: string) => ({
      matches: false,
      media: query,
      onchange: null,
      addListener: () => undefined,
      removeListener: () => undefined,
      addEventListener: () => undefined,
      removeEventListener: () => undefined,
      dispatchEvent: () => false
    })
  })
}

/** jsdom 未实现 scrollTo / scrollIntoView，弹窗与分页定位时会调用 */
if (!Element.prototype.scrollIntoView) {
  Element.prototype.scrollIntoView = () => undefined
}
