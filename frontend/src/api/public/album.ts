import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { AlbumItem, AlbumQuery } from '@/types/content'

/**
 * 前台相册接口（/api/public/albums，无需登录）。
 */

/** 相册分页列表（仅展示中的相册） */
export function getAlbumPageApi(params: AlbumQuery): Promise<PageResult<AlbumItem>> {
  return http.get<PageResult<AlbumItem>>('/public/albums', params)
}

/** 相册详情 */
export function getAlbumDetailApi(id: string): Promise<AlbumItem> {
  return http.get<AlbumItem>(`/public/albums/${id}`)
}
