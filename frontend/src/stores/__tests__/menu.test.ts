import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import type { MenuNode } from '@/types/menu'

/**
 * 后台菜单仓库测试：加载、缓存、失败状态、清空。
 */
const { getMenusApiMock } = vi.hoisted(() => ({ getMenusApiMock: vi.fn() }))

vi.mock('@/api/menu', () => ({ getMenusApi: getMenusApiMock }))

import { useMenuStore } from '@/stores/menu'

/** 测试菜单树 */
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
  }
]

describe('stores/menu', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('初始为空且未加载', () => {
    const store = useMenuStore()
    expect(store.menus).toEqual([])
    expect(store.isEmpty).toBe(false)
    expect(store.loaded).toBe(false)
  })

  it('加载成功后写入菜单并可查标题', async () => {
    getMenusApiMock.mockResolvedValue(menus)
    const store = useMenuStore()

    await store.loadMenus()

    expect(store.menus).toEqual(menus)
    expect(store.loaded).toBe(true)
    expect(store.isEmpty).toBe(false)
    expect(store.titleOf('/admin/articles')).toBe('文章管理')
    expect(store.titleOf('/admin/none')).toBeNull()
  })

  it('已加载时默认复用缓存，force 可强制刷新', async () => {
    getMenusApiMock.mockResolvedValue(menus)
    const store = useMenuStore()

    await store.loadMenus()
    await store.loadMenus()
    expect(getMenusApiMock).toHaveBeenCalledTimes(1)

    await store.loadMenus(true)
    expect(getMenusApiMock).toHaveBeenCalledTimes(2)
  })

  it('后端返回空数组时 isEmpty 为 true', async () => {
    getMenusApiMock.mockResolvedValue([])
    const store = useMenuStore()

    await store.loadMenus()

    expect(store.isEmpty).toBe(true)
  })

  it('加载失败时记录错误信息且不标记已加载', async () => {
    getMenusApiMock.mockRejectedValue(new Error('network'))
    const store = useMenuStore()

    await store.loadMenus()

    expect(store.errorMessage).toBe('菜单加载失败，请重试')
    expect(store.loaded).toBe(false)
    expect(store.loading).toBe(false)
  })

  it('reset 清空菜单、加载标记与错误信息', async () => {
    getMenusApiMock.mockResolvedValue(menus)
    const store = useMenuStore()
    await store.loadMenus()

    store.reset()

    expect(store.menus).toEqual([])
    expect(store.loaded).toBe(false)
    expect(store.errorMessage).toBe('')
  })
})
