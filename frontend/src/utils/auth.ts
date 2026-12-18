import type { UserInfo } from '@/types/user'

/**
 * 登录态本地存储读写。
 *
 * <p>token 与用户信息同时落 localStorage：刷新页面后 Pinia 可立即恢复登录态，
 * 避免首屏出现"先跳登录再跳回"的闪烁。</p>
 */

const TOKEN_KEY = 'school_history_token'

const USER_KEY = 'school_history_user'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

export function getStoredUser(): UserInfo | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as UserInfo
  } catch {
    // 本地数据结构被破坏时直接丢弃，避免影响登录流程
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export function setStoredUser(user: UserInfo): void {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function removeStoredUser(): void {
  localStorage.removeItem(USER_KEY)
}

/** 清空全部登录态（退出登录 / token 失效时调用） */
export function clearAuthStorage(): void {
  removeToken()
  removeStoredUser()
}
