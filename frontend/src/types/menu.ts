/**
 * 后台菜单类型，与后端 MenuVO 对齐。
 *
 * <p>菜单由 sys_permission 中 permType=1（目录）/2（菜单）的记录构建，
 * 后端已按当前用户角色过滤，前端只负责渲染，无需再次判权。</p>
 */

/** 菜单节点类型：1-目录 2-菜单 */
export type MenuType = 1 | 2

/** 后台菜单树节点 */
export interface MenuNode {
  /** 菜单ID */
  id: string
  /** 父级ID，'0' 表示顶级 */
  parentId: string
  /** 菜单名称 */
  permName: string
  /** 权限标识，如 admin:article:list */
  permCode: string
  /** 类型：1-目录 2-菜单 */
  permType: MenuType
  /** 前端路由路径，目录也可为空 */
  path: string | null
  /** 前端组件路径（预留） */
  component: string | null
  /** 菜单图标名（预留，前端暂不使用图标库） */
  icon: string | null
  /** 排序值 */
  sort: number
  /** 子菜单 */
  children: MenuNode[]
}
