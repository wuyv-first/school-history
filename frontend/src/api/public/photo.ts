import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { PhotoItem, PhotoQuery } from '@/types/content'

/**
 * 前台照片接口（/api/public/photos，无需登录）。
 */

/** 照片分页列表（仅展示中相册内的展示中照片） */
export function getPhotoPageApi(params: PhotoQuery): Promise<PageResult<PhotoItem>> {
  return http.get<PageResult<PhotoItem>>('/public/photos', params)
}
