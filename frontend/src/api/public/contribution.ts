import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { ContributionItem, ContributionQuery } from '@/types/audit'

/**
 * 前台投稿接口（/api/public/contributions，无需登录）。
 */

/** 公开投稿分页（仅审核通过的投稿，不返回联系方式） */
export function getPublicContributionPageApi(
  params: ContributionQuery
): Promise<PageResult<ContributionItem>> {
  return http.get<PageResult<ContributionItem>>('/public/contributions', params)
}

/** 投稿详情（仅审核通过的投稿） */
export function getPublicContributionDetailApi(id: string): Promise<ContributionItem> {
  return http.get<ContributionItem>(`/public/contributions/${id}`)
}
