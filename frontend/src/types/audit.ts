/**
 * 审核中心相关类型（留言 / 投稿）。
 */
import type { PageQuery } from '@/types/common'

/** 审核状态：0-待审核 1-通过 2-驳回 */
export type AuditStatus = 0 | 1 | 2

/** 审核结果入参：1-通过 2-驳回 */
export type AuditResult = 1 | 2

/** 校友留言 */
export interface MessageItem {
  id: string
  userId: string
  nickname: string | null
  avatar: string | null
  content: string
  auditStatus: AuditStatus
  auditRemark: string | null
  auditTime: string | null
  createTime: string
}

/** 留言分页查询参数 */
export interface MessageQuery extends PageQuery {
  auditStatus?: AuditStatus
}

/** 留言审核入参 */
export interface MessageAuditPayload {
  auditStatus: AuditResult
  auditRemark: string
}

/** 校史投稿 */
export interface ContributionItem {
  id: string
  userId: string
  nickname: string | null
  title: string
  content: string
  contact: string | null
  attachUrl: string | null
  auditStatus: AuditStatus
  auditRemark: string | null
  auditTime: string | null
  articleId: string | null
  createTime: string
}

/** 投稿分页查询参数 */
export interface ContributionQuery extends PageQuery {
  auditStatus?: AuditStatus
}

/** 投稿审核入参 */
export interface ContributionAuditPayload {
  auditStatus: AuditResult
  auditRemark: string
  /** 是否同时转为文章草稿 */
  createArticle: boolean
  /** 转文章时使用的分类ID */
  categoryId?: string
}
