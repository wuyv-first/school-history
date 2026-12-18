import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { loginApi } from '@/api/auth'
import { getProfileApi } from '@/api/user'
import type { LoginForm, LoginResult, RoleCode, UserInfo } from '@/types/user'
import {
  clearAuthStorage,
  getStoredUser,
  getToken,
  setStoredUser,
  setToken
} from '@/utils/auth'
import { hasAnyRole, hasPermission, isAdminRole } from '@/utils/permission'

/**
 * 用户状态仓库：token、用户信息、角色、权限列表。
 *
 * <p>初始化时从 localStorage 恢复，保证刷新页面后守卫判断不闪断；
 * 登出或 token 失效时统一清理，避免残留脏状态。</p>
 */
export const useUserStore = defineStore('user', () => {
  /** JWT 令牌 */
  const token = ref<string>(getToken())

  /** 当前用户信息 */
  const userInfo = ref<UserInfo | null>(getStoredUser())

  /** 角色编码列表 */
  const roles = computed<RoleCode[]>(() => userInfo.value?.roles ?? [])

  /** 权限标识列表 */
  const permissions = computed<string[]>(() => userInfo.value?.permissions ?? [])

  /** 是否已登录（以 token 是否存在为准） */
  const isLoggedIn = computed<boolean>(() => token.value.length > 0)

  /** 是否具备后台访问资格（内容管理员及以上） */
  const isAdmin = computed<boolean>(() => isAdminRole(roles.value))

  /** 展示名：优先昵称，其次用户名 */
  const displayName = computed<string>(() => {
    const info = userInfo.value
    if (!info) {
      return ''
    }
    return info.nickname || info.username
  })

  /**
   * 写入登录结果（token + 用户信息），同时持久化到 localStorage。
   */
  function setAuth(result: LoginResult): void {
    token.value = result.token
    userInfo.value = result.userInfo
    setToken(result.token)
    setStoredUser(result.userInfo)
  }

  /**
   * 登录：成功后写入登录态，失败由 Axios 拦截器统一提示。
   */
  async function login(form: LoginForm): Promise<void> {
    const result = await loginApi(form)
    setAuth(result)
  }

  /**
   * 重新拉取当前用户信息（角色/权限变更后同步）。
   */
  async function loadProfile(): Promise<void> {
    const info = await getProfileApi()
    userInfo.value = info
    setStoredUser(info)
  }

  /**
   * 退出登录：JWT 无状态，清空本地登录态即可。
   */
  function logout(): void {
    token.value = ''
    userInfo.value = null
    clearAuthStorage()
  }

  /** 是否命中任意所需角色 */
  function hasRole(requiredRoles: readonly RoleCode[]): boolean {
    return hasAnyRole(roles.value, requiredRoles)
  }

  /** 是否具备指定权限标识 */
  function can(permissionCode?: string): boolean {
    return hasPermission(permissions.value, permissionCode)
  }

  return {
    token,
    userInfo,
    roles,
    permissions,
    isLoggedIn,
    isAdmin,
    displayName,
    setAuth,
    login,
    loadProfile,
    logout,
    hasRole,
    can
  }
})
