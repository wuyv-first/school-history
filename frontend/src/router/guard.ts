import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'
import type { RoleCode } from '@/types/user'

/**
 * 全局路由守卫。
 *
 * <p>校验顺序：公开路由放行 → 未登录跳登录页（带 redirect）→ 角色不足跳 403。
 * 角色校验基于 token 解析出的用户角色，<b>不是</b>只判断 token 是否存在。</p>
 */
export function setupRouterGuards(router: Router): void {
  router.beforeEach((to) => {
    const userStore = useUserStore()

    const appTitle = import.meta.env.VITE_APP_TITLE || '校史馆'
    document.title = to.meta.title ? `${to.meta.title} · ${appTitle}` : appTitle

    const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
    const isPublic = to.matched.some((record) => record.meta.public)

    // 已登录用户访问登录页，直接回首页
    if (to.name === 'Login' && userStore.isLoggedIn) {
      return { name: 'Home' }
    }

    if (!requiresAuth && isPublic) {
      return true
    }

    if (requiresAuth && !userStore.isLoggedIn) {
      return { name: 'Login', query: { redirect: to.fullPath } }
    }

    // 父子路由的角色要求逐层校验：父级允许进入后，子级仍可按更严格角色限制
    const roleChecks = to.matched
      .map((record) => record.meta.roles)
      .filter((roles): roles is readonly RoleCode[] => Boolean(roles && roles.length > 0))
    const roleAllowed = roleChecks.every((roles) => userStore.hasRole(roles))
    if (!roleAllowed) {
      return { name: 'Forbidden', query: { from: to.fullPath } }
    }

    return true
  })
}

export default setupRouterGuards
