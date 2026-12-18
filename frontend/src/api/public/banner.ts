import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { BannerItem, BannerQuery } from '@/types/content'

/**
 * 前台轮播图接口（/api/public/banners，无需登录）。
 */

/** 轮播图分页列表（仅展示中的轮播图，按排序值升序） */
export function getBannerPageApi(params: BannerQuery): Promise<PageResult<BannerItem>> {
  return http.get<PageResult<BannerItem>>('/public/banners', params)
}
