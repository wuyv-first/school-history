import type { RoleCode } from '@/types/user'

/**
 * 角色 / 权限判定工具，路由守卫与 v-permission 指令共用。
 */

/**
 * 判断是否命中任意一个所需角色。
 *
 * @param userRoles     当前用户角色编码
 * @param requiredRoles 路由或按钮要求的角色；为空表示不限制
 */
export function hasAnyRole(userRoles: readonly string[], requiredRoles?: readonly RoleCode[]): boolean {
  if (!requiredRoles || requiredRoles.length === 0) {
    return true
  }
  return requiredRoles.some((role) => userRoles.includes(role))
}

/**
 * 判断是否具备指定权限标识。
 *
 * @param userPermissions 当前用户权限标识列表
 * @param permissionCode  权限标识，如 admin:article:add；为空表示不限制
 */
export function hasPermission(userPermissions: readonly string[], permissionCode?: string): boolean {
  if (!permissionCode) {
    return true
  }
  return userPermissions.includes(permissionCode)
}

/** 是否属于后台角色（内容管理员及以上） */
export function isAdminRole(userRoles: readonly string[]): boolean {
  return hasAnyRole(userRoles, ['SUPER_ADMIN', 'CONTENT_ADMIN'])
}
