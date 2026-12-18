import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { ContributionItem, ContributionQuery } from '@/types/audit'
import type { ContributionSubmitPayload } from '@/types/client'

/**
 * 我的投稿接口（/api/user/contributions，需登录）。
 */

const URL = '/user/contributions'

/** 提交投稿（提交后进入待审核状态） */
export function submitContributionApi(data: ContributionSubmitPayload): Promise<string> {
  return http.post<string>(URL, data)
}

/** 我的投稿分页（含审核状态、备注与转文章ID） */
export function getMyContributionPageApi(
  params: ContributionQuery
): Promise<PageResult<ContributionItem>> {
  return http.get<PageResult<ContributionItem>>(URL, params)
}

/** 删除我的投稿（仅未通过审核的投稿可删除） */
export function deleteMyContributionApi(id: string): Promise<void> {
  return http.delete<void>(`${URL}/${id}`)
}
