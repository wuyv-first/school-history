import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { CollectionItem, CollectionPayload, CollectionQuery, CollectionTargetType } from '@/types/client'

/**
 * 我的收藏接口（/api/user/collections，需登录）。
 */

const URL = '/user/collections'

/** 添加收藏（重复收藏幂等，返回收藏记录ID） */
export function addCollectionApi(data: CollectionPayload): Promise<string> {
  return http.post<string>(URL, data)
}

/** 我的收藏分页 */
export function getMyCollectionPageApi(params: CollectionQuery): Promise<PageResult<CollectionItem>> {
  return http.get<PageResult<CollectionItem>>(URL, params)
}

/** 取消收藏 */
export function cancelCollectionApi(id: string): Promise<void> {
  return http.delete<void>(`${URL}/${id}`)
}

/** 查询指定目标是否已收藏（详情页收藏状态回显） */
export function checkCollectionApi(params: {
  targetType: CollectionTargetType
  targetId: string
}): Promise<boolean> {
  return http.get<boolean>(`${URL}/check`, params)
}
