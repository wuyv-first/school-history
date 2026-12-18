/**
 * 前台用户互动相关类型，与后端 CollectionVO / 各提交 DTO 对齐。
 */
import type { PageQuery } from '@/types/common'
import type { SiteConfig } from '@/types/system'

/** 收藏目标类型：文章 / 图片 / 时间轴事件 */
export type CollectionTargetType = 'ARTICLE' | 'PHOTO' | 'EVENT'

/** 我的收藏 */
export interface CollectionItem {
  id: string
  targetType: CollectionTargetType
  targetId: string
  /** 收藏目标的标题 */
  targetTitle: string | null
  /** 收藏目标的主图 */
  targetImage: string | null
  createTime: string
}

/** 我的收藏分页查询参数 */
export interface CollectionQuery extends PageQuery {
  targetType?: CollectionTargetType
}

/** 收藏入参 */
export interface CollectionPayload {
  targetType: CollectionTargetType
  targetId: string
}

/** 留言提交入参 */
export interface MessageSubmitPayload {
  content: string
}

/** 投稿提交入参 */
export interface ContributionSubmitPayload {
  title: string
  content: string
  contact?: string
  attachUrl?: string
}

/** 个人资料修改入参 */
export interface ProfileUpdatePayload {
  nickname: string
  email?: string
  phone?: string
  avatar?: string
}

/** 修改密码入参 */
export interface PasswordUpdatePayload {
  oldPassword: string
  newPassword: string
}

/** 前台公开配置（后端只下发 is_public = 1 的配置项） */
export type PublicConfig = Partial<SiteConfig>
