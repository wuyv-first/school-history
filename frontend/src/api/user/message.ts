import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { MessageItem, MessageQuery } from '@/types/audit'
import type { MessageSubmitPayload } from '@/types/client'

/**
 * 我的留言接口（/api/user/messages，需登录）。
 *
 * <p>提交人与查询范围均由服务端从 token 解析，前端无法指定他人。</p>
 */

const URL = '/user/messages'

/** 提交留言（提交后进入待审核状态） */
export function submitMessageApi(data: MessageSubmitPayload): Promise<string> {
  return http.post<string>(URL, data)
}

/** 我的留言分页（含审核状态与备注） */
export function getMyMessagePageApi(params: MessageQuery): Promise<PageResult<MessageItem>> {
  return http.get<PageResult<MessageItem>>(URL, params)
}

/** 删除我的留言 */
export function deleteMyMessageApi(id: string): Promise<void> {
  return http.delete<void>(`${URL}/${id}`)
}
