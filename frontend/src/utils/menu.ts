import type { MenuNode } from '@/types/menu'

/**
 * 菜单树工具：路径匹配、标题查找、面包屑链路计算。
 */

/**
 * 查找从根到指定路径的菜单链路。
 *
 * @param menus 菜单树
 * @param path  当前路由路径
 * @returns 命中时返回 [一级, 二级, ...]；未命中返回 null
 */
export function findMenuTrail(menus: readonly MenuNode[], path: string): MenuNode[] | null {
  for (const menu of menus) {
    if (menu.path === path) {
      return [menu]
    }
    if (menu.children.length > 0) {
      const childTrail = findMenuTrail(menu.children, path)
      if (childTrail) {
        return [menu, ...childTrail]
      }
    }
  }
  return null
}

/**
 * 按路径取菜单名称，未命中返回 null。
 */
export function findMenuTitle(menus: readonly MenuNode[], path: string): string | null {
  const trail = findMenuTrail(menus, path)
  if (!trail || trail.length === 0) {
    return null
  }
  return trail[trail.length - 1].permName
}
