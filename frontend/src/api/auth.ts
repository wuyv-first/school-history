import { http } from '@/utils/request'
import type { LoginForm, LoginResult } from '@/types/user'

/**
 * 认证相关接口（登录 / 注册）。
 */

/** 登录：成功返回 token 与用户信息（含角色、权限码） */
export function loginApi(data: LoginForm): Promise<LoginResult> {
  return http.post<LoginResult>('/public/auth/login', data)
}

/** 注册：默认赋予 USER 角色，返回新用户ID */
export function registerApi(data: LoginForm & {
  nickname: string
  email?: string
  phone?: string
}): Promise<string> {
  return http.post<string>('/public/auth/register', data)
}

/** 退出登录：JWT 无状态，前端清除本地登录态即可 */
export function logoutApi(): Promise<void> {
  return Promise.resolve()
}
