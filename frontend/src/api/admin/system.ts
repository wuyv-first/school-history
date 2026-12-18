import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  AdminStatistics,
  AdminUserItem,
  AdminUserPayload,
  AdminUserQuery,
  PermissionNode,
  RoleItem,
  RolePayload,
  RoleQuery,
  SiteConfig
} from '@/types/system'

/**
 * 系统管理 · 后台接口（用户 / 角色 / 权限 / 统计 / 站点配置）。
 *
 * <p>用户、角色、权限与配置接口仅超级管理员可访问，统计接口内容管理员也可访问。</p>
 */

const USER_URL = '/admin/users'
const ROLE_URL = '/admin/roles'
const PERMISSION_URL = '/admin/permissions'
const STATISTICS_URL = '/admin/statistics'
const CONFIG_URL = '/admin/config'

/* ==================== 用户 ==================== */

/** 用户分页列表 */
export function getUserPageApi(params: AdminUserQuery): Promise<PageResult<AdminUserItem>> {
  return http.get<PageResult<AdminUserItem>>(USER_URL, params)
}

/** 新增用户 */
export function createUserApi(data: AdminUserPayload): Promise<string> {
  return http.post<string>(USER_URL, data)
}

/** 编辑用户 */
export function updateUserApi(id: string, data: AdminUserPayload): Promise<void> {
  return http.put<void>(`${USER_URL}/${id}`, data)
}

/** 删除用户 */
export function deleteUserApi(id: string): Promise<void> {
  return http.delete<void>(`${USER_URL}/${id}`)
}

/** 启用 / 禁用用户 */
export function updateUserStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${USER_URL}/${id}/status`, { status })
}

/** 重置用户密码 */
export function resetUserPasswordApi(id: string, newPassword: string): Promise<void> {
  return http.put<void>(`${USER_URL}/${id}/password`, { newPassword })
}

/** 给用户分配角色 */
export function assignUserRolesApi(id: string, roleIds: string[]): Promise<void> {
  return http.put<void>(`${USER_URL}/${id}/roles`, { roleIds })
}

/* ==================== 角色 ==================== */

/** 角色分页列表 */
export function getRolePageApi(params: RoleQuery): Promise<PageResult<RoleItem>> {
  return http.get<PageResult<RoleItem>>(ROLE_URL, params)
}

/** 角色下拉列表（启用中的角色，不分页） */
export function getRoleOptionsApi(): Promise<RoleItem[]> {
  return http.get<RoleItem[]>(`${ROLE_URL}/options`)
}

/** 新增角色 */
export function createRoleApi(data: RolePayload): Promise<string> {
  return http.post<string>(ROLE_URL, data)
}

/** 编辑角色 */
export function updateRoleApi(id: string, data: RolePayload): Promise<void> {
  return http.put<void>(`${ROLE_URL}/${id}`, data)
}

/** 删除角色 */
export function deleteRoleApi(id: string): Promise<void> {
  return http.delete<void>(`${ROLE_URL}/${id}`)
}

/** 启用 / 禁用角色 */
export function updateRoleStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${ROLE_URL}/${id}/status`, { status })
}

/** 给角色分配权限 */
export function assignRolePermissionsApi(id: string, permissionIds: string[]): Promise<void> {
  return http.put<void>(`${ROLE_URL}/${id}/permissions`, { permissionIds })
}

/* ==================== 权限 ==================== */

/** 全量权限树（含按钮） */
export function getPermissionTreeApi(): Promise<PermissionNode[]> {
  return http.get<PermissionNode[]>(`${PERMISSION_URL}/tree`)
}

/* ==================== 统计 ==================== */

/** 后台概览统计 */
export function getStatisticsApi(): Promise<AdminStatistics> {
  return http.get<AdminStatistics>(STATISTICS_URL)
}

/* ==================== 站点配置 ==================== */

/** 读取站点配置 */
export function getSiteConfigApi(): Promise<Record<string, string>> {
  return http.get<Record<string, string>>(CONFIG_URL)
}

/** 保存站点配置 */
export function updateSiteConfigApi(data: SiteConfig): Promise<void> {
  return http.put<void>(CONFIG_URL, data)
}
