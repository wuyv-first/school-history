import { describe, expect, it } from 'vitest'
import { h } from 'vue'
import { mount } from '@vue/test-utils'
import { ElMenu } from 'element-plus'
import AdminMenu from '@/components/admin/AdminMenu.vue'
import type { MenuNode } from '@/types/menu'

/**
 * 侧边菜单递归渲染测试：目录渲染为 sub-menu，叶子渲染为 menu-item。
 */
const menus: MenuNode[] = [
  {
    id: '1',
    parentId: '0',
    permName: '内容管理',
    permCode: 'admin:content',
    permType: 1,
    path: null,
    component: null,
    icon: null,
    sort: 1,
    children: [
      {
        id: '11',
        parentId: '1',
        permName: '文章管理',
        permCode: 'admin:article:list',
        permType: 2,
        path: '/admin/articles',
        component: null,
        icon: null,
        sort: 1,
        children: []
      }
    ]
  },
  {
    id: '2',
    parentId: '0',
    permName: '数据概览',
    permCode: 'admin:dashboard',
    permType: 2,
    path: '/admin/dashboard',
    component: null,
    icon: null,
    sort: 2,
    children: []
  }
]

/**
 * el-sub-menu / el-menu-item 需要 el-menu 提供的上下文，因此包一层 el-menu 挂载。
 *
 * @param items 菜单树
 */
function mountMenu(items: MenuNode[]) {
  return mount(() => h(ElMenu, null, { default: () => h(AdminMenu, { items }) }))
}

describe('AdminMenu', () => {
  it('目录渲染为 sub-menu，叶子渲染为 menu-item', () => {
    const wrapper = mountMenu(menus)

    expect(wrapper.text()).toContain('内容管理')
    expect(wrapper.text()).toContain('文章管理')
    expect(wrapper.text()).toContain('数据概览')
    expect(wrapper.findAll('.el-sub-menu')).toHaveLength(1)
    expect(wrapper.findAll('.el-menu-item')).toHaveLength(2)
  })

  it('菜单项 index 优先使用路由路径，缺失时退化为ID', () => {
    const wrapper = mountMenu([{ ...menus[1], path: null }, menus[1]])

    const indexes = wrapper.findAllComponents({ name: 'ElMenuItem' }).map((item) => item.props('index'))
    expect(indexes).toEqual(['2', '/admin/dashboard'])
  })

  it('空菜单不渲染任何节点', () => {
    const wrapper = mountMenu([])

    expect(wrapper.findAll('.el-sub-menu')).toHaveLength(0)
    expect(wrapper.findAll('.el-menu-item')).toHaveLength(0)
  })
})
