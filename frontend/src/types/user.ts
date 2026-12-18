/**
 * 用户与鉴权相关类型，与后端 UserInfoVO / LoginVO 对齐。
 */

/** 三级角色编码 */
export type RoleCode = 'SUPER_ADMIN' | 'CONTENT_ADMIN' | 'USER'

/** 当前登录用户信息（不含密码） */
export interface UserInfo {
  /** 用户ID（后端 Long 序列化为字符串，避免精度丢失） */
  id: string
  username: string
  nickname: string | null
  avatar: string | null
  email?: string | null
  phone?: string | null
  /** 状态：1-正常 0-禁用 */
  status?: number
  /** 角色编码列表 */
  roles: RoleCode[]
  /** 角色名称列表 */
  roleNames?: string[]
  /** 权限标识列表，用于按钮级控制 */
  permissions: string[]
  lastLoginTime?: string | null
}

/** 登录入参 */
export interface LoginForm {
  username: string
  password: string
}

/** 登录返回 */
export interface LoginResult {
  token: string
  tokenType: string
  expiresIn: number
  userInfo: UserInfo
}
