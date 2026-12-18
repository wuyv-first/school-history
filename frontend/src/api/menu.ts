import { http } from '@/utils/request'
import type { MenuNode } from '@/types/menu'

/**
 * 后台侧边菜单接口（/api/user/menus）。
 *
 * <p>返回当前登录用户可见的菜单树（目录 + 菜单，不含按钮权限点），
 * 服务端已按角色过滤，无权限的菜单不会下发。</p>
 */
export function getMenusApi(): Promise<MenuNode[]> {
  return http.get<MenuNode[]>('/user/menus')
}
