import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getMenusApi } from '@/api/menu'
import type { MenuNode } from '@/types/menu'
import { findMenuTitle } from '@/utils/menu'

/**
 * 后台菜单仓库。
 *
 * <p>菜单由后端按角色下发，属于"按登录态变化"的数据：登录后首次进入后台时加载，
 * 退出登录时清空，避免换账号后残留上一个用户的菜单。</p>
 */
export const useMenuStore = defineStore('menu', () => {
  /** 菜单树 */
  const menus = ref<MenuNode[]>([])

  /** 是否正在加载 */
  const loading = ref(false)

  /** 是否已成功加载（避免每次切换路由重复请求） */
  const loaded = ref(false)

  /** 加载失败提示 */
  const errorMessage = ref('')

  /** 菜单是否为空（加载完成且无数据） */
  const isEmpty = computed<boolean>(() => loaded.value && menus.value.length === 0)

  /**
   * 加载菜单；已加载过则直接复用，传入 force 可强制刷新。
   */
  async function loadMenus(force = false): Promise<void> {
    if (loading.value || (loaded.value && !force)) {
      return
    }
    loading.value = true
    errorMessage.value = ''
    try {
      menus.value = await getMenusApi()
      loaded.value = true
    } catch {
      // 具体错误提示由 Axios 拦截器统一弹出，这里只保留页面级失败状态用于重试
      errorMessage.value = '菜单加载失败，请重试'
    } finally {
      loading.value = false
    }
  }

  /** 按路径取菜单名称，用于面包屑与占位页标题 */
  function titleOf(path: string): string | null {
    return findMenuTitle(menus.value, path)
  }

  /** 清空菜单（退出登录时调用） */
  function reset(): void {
    menus.value = []
    loaded.value = false
    errorMessage.value = ''
  }

  return {
    menus,
    loading,
    loaded,
    errorMessage,
    isEmpty,
    loadMenus,
    titleOf,
    reset
  }
})
