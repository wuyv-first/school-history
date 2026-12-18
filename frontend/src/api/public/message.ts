import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { MessageItem, MessageQuery } from '@/types/audit'

/**
 * 前台留言接口（/api/public/messages，无需登录）。
 */

/** 公开留言分页（仅审核通过的留言） */
export function getPublicMessagePageApi(params: MessageQuery): Promise<PageResult<MessageItem>> {
  return http.get<PageResult<MessageItem>>('/public/messages', params)
}
