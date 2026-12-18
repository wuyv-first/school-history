import { describe, expect, it } from 'vitest'
import { findMenuTitle, findMenuTrail } from '@/utils/menu'
import type { MenuNode } from '@/types/menu'

/**
 * 构造菜单节点的测试替身，只关心 path / permName / children 三个字段。
 *
 * @param id       节点ID
 * @param title    菜单名称
 * @param path     路由路径
 * @param children 子菜单
 */
function node(id: string, title: string, path: string | null, children: MenuNode[] = []): MenuNode {
  return {
    id,
    parentId: '0',
    permName: title,
    permCode: `admin:${id}`,
    permType: children.length > 0 ? 1 : 2,
    path,
    component: null,
    icon: null,
    sort: 1,
    children
  }
}

/** 测试菜单树：内容管理（文章 / 栏目）、系统管理（用户） */
const menus: MenuNode[] = [
  node('1', '内容管理', null, [
    node('11', '文章管理', '/admin/articles'),
    node('12', '栏目管理', '/admin/categories')
  ]),
  node('2', '系统管理', '/admin/system', [node('21', '用户管理', '/admin/users')])
]

/**
 * 菜单树工具测试：面包屑链路与标题查找。
 */
describe('utils/menu', () => {
  it('命中一级菜单返回单元素链路', () => {
    const trail = findMenuTrail(menus, '/admin/system')
    expect(trail?.map((item) => item.permName)).toEqual(['系统管理'])
  })

  it('命中二级菜单返回完整链路', () => {
    const trail = findMenuTrail(menus, '/admin/users')
    expect(trail?.map((item) => item.permName)).toEqual(['系统管理', '用户管理'])
  })

  it('未命中返回 null', () => {
    expect(findMenuTrail(menus, '/admin/unknown')).toBeNull()
    expect(findMenuTrail([], '/admin/users')).toBeNull()
  })

  it('findMenuTitle 返回叶子节点名称', () => {
    expect(findMenuTitle(menus, '/admin/articles')).toBe('文章管理')
  })

  it('findMenuTitle 未命中返回 null', () => {
    expect(findMenuTitle(menus, '/admin/none')).toBeNull()
  })
})
