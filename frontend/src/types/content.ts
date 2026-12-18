/**
 * 后台内容管理相关类型，与后端 VO / DTO 一一对应。
 *
 * <p>所有主键由后端序列化为字符串，避免 JS 大整数精度丢失，因此统一使用 string。</p>
 */
import type { PageQuery } from '@/types/common'

/** 栏目（文章分类） */
export interface CategoryItem {
  id: string
  name: string
  description: string | null
  sort: number
  /** 1-启用 0-停用 */
  status: number
  /** 分类下文章数（后台列表返回） */
  articleCount: number | null
}

/** 栏目新增 / 编辑入参 */
export interface CategoryPayload {
  name: string
  description: string
  sort: number
  status: number
}

/** 文章列表项 */
export interface ArticleItem {
  id: string
  title: string
  categoryId: string
  categoryName: string | null
  coverUrl: string | null
  summary: string | null
  author: string | null
  /** 0-草稿 1-已发布 */
  status: number
  viewCount: number
  /** 1-置顶 0-否 */
  isTop: number
  publishTime: string | null
  createTime: string
}

/** 文章详情（列表字段 + 正文） */
export interface ArticleDetail extends ArticleItem {
  content: string | null
  updateTime: string | null
}

/** 文章新增 / 编辑入参 */
export interface ArticlePayload {
  title: string
  categoryId: string
  coverUrl: string
  summary: string
  content: string
  author: string
  status: number
  isTop: number
}

/** 文章分页查询参数 */
export interface ArticleQuery extends PageQuery {
  categoryId?: string
  status?: number
}

/** 大事记 */
export interface HistoryEventItem {
  id: string
  year: number
  month: number | null
  title: string
  description: string | null
  imageUrl: string | null
  sort: number
  status: number
  createTime: string
  updateTime: string
}

/** 大事记新增 / 编辑入参 */
export interface HistoryEventPayload {
  year: number
  month: number | null
  title: string
  description: string
  imageUrl: string
  sort: number
  status: number
}

/** 大事记分页查询参数 */
export interface HistoryEventQuery extends PageQuery {
  year?: number
  status?: number
}

/** 相册 */
export interface AlbumItem {
  id: string
  name: string
  coverUrl: string | null
  description: string | null
  sort: number
  status: number
  photoCount: number | null
  createTime: string
  updateTime: string
}

/** 相册新增 / 编辑入参 */
export interface AlbumPayload {
  name: string
  coverUrl: string
  description: string
  sort: number
  status: number
}

/** 相册分页查询参数 */
export interface AlbumQuery extends PageQuery {
  status?: number
}

/** 照片 */
export interface PhotoItem {
  id: string
  albumId: string
  albumName: string | null
  title: string | null
  imageUrl: string
  description: string | null
  shootYear: number | null
  sort: number
  status: number
  createTime: string
  updateTime: string
}

/** 照片新增 / 编辑入参 */
export interface PhotoPayload {
  albumId: string
  title: string
  imageUrl: string
  description: string
  shootYear: number | null
  sort: number
  status: number
}

/** 照片分页查询参数 */
export interface PhotoQuery extends PageQuery {
  albumId?: string
  status?: number
}

/** 轮播图 */
export interface BannerItem {
  id: string
  title: string
  imageUrl: string
  linkUrl: string | null
  sort: number
  status: number
  createTime: string
  updateTime: string
}

/** 轮播图新增 / 编辑入参 */
export interface BannerPayload {
  title: string
  imageUrl: string
  linkUrl: string
  sort: number
  status: number
}

/** 轮播图分页查询参数 */
export interface BannerQuery extends PageQuery {
  status?: number
}

/** 图片上传结果 */
export interface UploadResult {
  url: string
  objectKey: string
  originalName: string
  size: number
  contentType: string
}
