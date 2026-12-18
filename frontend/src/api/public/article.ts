import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { ArticleDetail, ArticleItem, ArticleQuery } from '@/types/content'

/**
 * 前台文章接口（/api/public/articles，无需登录）。
 */

/** 文章分页列表（仅已发布文章） */
export function getArticlePageApi(params: ArticleQuery): Promise<PageResult<ArticleItem>> {
  return http.get<PageResult<ArticleItem>>('/public/articles', params)
}

/** 文章详情（仅已发布文章，访问后浏览量 +1） */
export function getArticleDetailApi(id: string): Promise<ArticleDetail> {
  return http.get<ArticleDetail>(`/public/articles/${id}`)
}
