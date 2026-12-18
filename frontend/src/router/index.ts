import { createRouter, createWebHistory } from 'vue-router'
import { routes } from '@/router/routes'
import { setupRouterGuards } from '@/router/guard'

/**
 * 路由实例：history 模式，配合 Nginx try_files 与 Vite dev server 的 SPA 回退。
 */
const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

setupRouterGuards(router)

export default router
