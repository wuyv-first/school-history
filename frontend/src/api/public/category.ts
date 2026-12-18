import { http } from '@/utils/request'
import type { CategoryItem } from '@/types/content'

/**
 * 前台栏目接口（/api/public/categories，无需登录）。
 */

/** 启用中的栏目列表，用于前台文章筛选 */
export function getPublicCategoryListApi(): Promise<CategoryItem[]> {
  return http.get<CategoryItem[]>('/public/categories')
}
