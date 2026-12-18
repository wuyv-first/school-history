import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  ContributionAuditPayload,
  ContributionItem,
  ContributionQuery,
  MessageAuditPayload,
  MessageItem,
  MessageQuery
} from '@/types/audit'

/**
 * 审核中心 · 后台接口（留言 / 投稿）。
 *
 * <p>权限：内容管理员及以上角色；审核结果 1-通过 2-驳回，驳回必须填写原因。</p>
 */

const MESSAGE_URL = '/admin/messages'
const CONTRIBUTION_URL = '/admin/contributions'

/** 留言分页列表（可按审核状态筛选） */
export function getMessagePageApi(params: MessageQuery): Promise<PageResult<MessageItem>> {
  return http.get<PageResult<MessageItem>>(MESSAGE_URL, params)
}

/** 留言审核 */
export function auditMessageApi(id: string, data: MessageAuditPayload): Promise<void> {
  return http.put<void>(`${MESSAGE_URL}/${id}/audit`, data)
}

/** 删除留言 */
export function deleteMessageApi(id: string): Promise<void> {
  return http.delete<void>(`${MESSAGE_URL}/${id}`)
}

/** 投稿分页列表（可按审核状态筛选） */
export function getContributionPageApi(params: ContributionQuery): Promise<PageResult<ContributionItem>> {
  return http.get<PageResult<ContributionItem>>(CONTRIBUTION_URL, params)
}

/** 投稿审核（通过时可选转为文章草稿） */
export function auditContributionApi(id: string, data: ContributionAuditPayload): Promise<void> {
  return http.put<void>(`${CONTRIBUTION_URL}/${id}/audit`, data)
}

/** 删除投稿 */
export function deleteContributionApi(id: string): Promise<void> {
  return http.delete<void>(`${CONTRIBUTION_URL}/${id}`)
}
