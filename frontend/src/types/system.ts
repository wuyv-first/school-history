/**
 * 系统管理与数据概览相关类型（用户 / 角色 / 权限 / 统计 / 站点配置）。
 */
import type { PageQuery } from '@/types/common'

/** 后台用户列表项 */
export interface AdminUserItem {
  id: string
  username: string
  nickname: string
  email: string | null
  phone: string | null
  /** 1-正常 0-禁用 */
  status: number
  roleIds: string[]
  roleNames: string[]
  lastLoginTime: string | null
  createTime: string
}

/** 用户分页查询参数 */
export interface AdminUserQuery extends PageQuery {
  status?: number
  roleCode?: string
}

/** 用户新增 / 编辑入参（用户名与密码仅新增时生效） */
export interface AdminUserPayload {
  username?: string
  password?: string
  nickname: string
  email: string
  phone: string
  avatar: string
  status: number
  roleIds: string[]
}

/** 角色 */
export interface RoleItem {
  id: string
  roleCode: string
  roleName: string
  description: string | null
  sort: number
  status: number
  /** 已分配的权限ID */
  permissionIds: string[] | null
  /** 绑定用户数 */
  userCount: number | null
}

/** 角色分页查询参数 */
export interface RoleQuery extends PageQuery {
  status?: number
}

/** 角色新增 / 编辑入参 */
export interface RolePayload {
  roleCode: string
  roleName: string
  description: string
  sort: number
  status: number
}

/** 权限树节点（目录 / 菜单 / 按钮） */
export interface PermissionNode {
  id: string
  parentId: string
  permName: string
  permCode: string
  /** 1-目录 2-菜单 3-按钮 */
  permType: number
  path: string | null
  component: string | null
  icon: string | null
  sort: number
  status: number
  children: PermissionNode[]
}

/** 后台数据概览统计 */
export interface AdminStatistics {
  articleTotal: number
  articlePublished: number
  categoryTotal: number
  historyEventTotal: number
  albumTotal: number
  photoTotal: number
  bannerTotal: number
  messageTotal: number
  messagePending: number
  contributionTotal: number
  contributionPending: number
  userTotal: number
}

/** 站点配置表单（键值对，键与后端 sys_config.config_key 对齐） */
export interface SiteConfig {
  siteName: string
  siteIntro: string
  contactPhone: string
  contactEmail: string
  address: string
  icpNumber: string
}

/** 站点配置键集合 */
export type SiteConfigKey = keyof SiteConfig
