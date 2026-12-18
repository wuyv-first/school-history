import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type {
  AlbumItem,
  AlbumPayload,
  AlbumQuery,
  ArticleDetail,
  ArticleItem,
  ArticlePayload,
  ArticleQuery,
  BannerItem,
  BannerPayload,
  BannerQuery,
  CategoryItem,
  CategoryPayload,
  HistoryEventItem,
  HistoryEventPayload,
  HistoryEventQuery,
  PhotoItem,
  PhotoPayload,
  PhotoQuery,
  UploadResult
} from '@/types/content'

/**
 * 内容管理 · 后台接口（/api/admin/**）。
 *
 * <p>权限：内容管理员及以上角色；栏目为不分页列表，其余内容为分页列表。</p>
 */

const CATEGORY_URL = '/admin/categories'
const ARTICLE_URL = '/admin/articles'
const EVENT_URL = '/admin/history-events'
const ALBUM_URL = '/admin/albums'
const PHOTO_URL = '/admin/photos'
const BANNER_URL = '/admin/banners'

/* ==================== 栏目 ==================== */

/** 栏目列表（不分页，含停用分类与文章数） */
export function getCategoryListApi(params?: { keyword?: string }): Promise<CategoryItem[]> {
  return http.get<CategoryItem[]>(CATEGORY_URL, params)
}

/** 新增栏目 */
export function createCategoryApi(data: CategoryPayload): Promise<string> {
  return http.post<string>(CATEGORY_URL, data)
}

/** 编辑栏目 */
export function updateCategoryApi(id: string, data: CategoryPayload): Promise<void> {
  return http.put<void>(`${CATEGORY_URL}/${id}`, data)
}

/** 删除栏目 */
export function deleteCategoryApi(id: string): Promise<void> {
  return http.delete<void>(`${CATEGORY_URL}/${id}`)
}

/* ==================== 文章 ==================== */

/** 文章分页列表（含草稿） */
export function getArticlePageApi(params: ArticleQuery): Promise<PageResult<ArticleItem>> {
  return http.get<PageResult<ArticleItem>>(ARTICLE_URL, params)
}

/** 文章详情（编辑回显，含正文） */
export function getArticleDetailApi(id: string): Promise<ArticleDetail> {
  return http.get<ArticleDetail>(`${ARTICLE_URL}/${id}`)
}

/** 新增文章 */
export function createArticleApi(data: ArticlePayload): Promise<string> {
  return http.post<string>(ARTICLE_URL, data)
}

/** 编辑文章 */
export function updateArticleApi(id: string, data: ArticlePayload): Promise<void> {
  return http.put<void>(`${ARTICLE_URL}/${id}`, data)
}

/** 删除文章 */
export function deleteArticleApi(id: string): Promise<void> {
  return http.delete<void>(`${ARTICLE_URL}/${id}`)
}

/** 文章状态切换（草稿 ⇄ 已发布） */
export function updateArticleStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${ARTICLE_URL}/${id}/status`, { status })
}

/* ==================== 大事记 ==================== */

/** 大事记分页列表 */
export function getHistoryEventPageApi(params: HistoryEventQuery): Promise<PageResult<HistoryEventItem>> {
  return http.get<PageResult<HistoryEventItem>>(EVENT_URL, params)
}

/** 新增大事记 */
export function createHistoryEventApi(data: HistoryEventPayload): Promise<string> {
  return http.post<string>(EVENT_URL, data)
}

/** 编辑大事记 */
export function updateHistoryEventApi(id: string, data: HistoryEventPayload): Promise<void> {
  return http.put<void>(`${EVENT_URL}/${id}`, data)
}

/** 删除大事记 */
export function deleteHistoryEventApi(id: string): Promise<void> {
  return http.delete<void>(`${EVENT_URL}/${id}`)
}

/** 大事记状态切换（展示 ⇄ 隐藏） */
export function updateHistoryEventStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${EVENT_URL}/${id}/status`, { status })
}

/* ==================== 相册 ==================== */

/** 相册分页列表 */
export function getAlbumPageApi(params: AlbumQuery): Promise<PageResult<AlbumItem>> {
  return http.get<PageResult<AlbumItem>>(ALBUM_URL, params)
}

/** 新增相册 */
export function createAlbumApi(data: AlbumPayload): Promise<string> {
  return http.post<string>(ALBUM_URL, data)
}

/** 编辑相册 */
export function updateAlbumApi(id: string, data: AlbumPayload): Promise<void> {
  return http.put<void>(`${ALBUM_URL}/${id}`, data)
}

/** 删除相册 */
export function deleteAlbumApi(id: string): Promise<void> {
  return http.delete<void>(`${ALBUM_URL}/${id}`)
}

/** 相册状态切换 */
export function updateAlbumStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${ALBUM_URL}/${id}/status`, { status })
}

/* ==================== 照片 ==================== */

/** 照片分页列表 */
export function getPhotoPageApi(params: PhotoQuery): Promise<PageResult<PhotoItem>> {
  return http.get<PageResult<PhotoItem>>(PHOTO_URL, params)
}

/** 新增照片 */
export function createPhotoApi(data: PhotoPayload): Promise<string> {
  return http.post<string>(PHOTO_URL, data)
}

/** 编辑照片 */
export function updatePhotoApi(id: string, data: PhotoPayload): Promise<void> {
  return http.put<void>(`${PHOTO_URL}/${id}`, data)
}

/** 删除照片 */
export function deletePhotoApi(id: string): Promise<void> {
  return http.delete<void>(`${PHOTO_URL}/${id}`)
}

/** 照片状态切换 */
export function updatePhotoStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${PHOTO_URL}/${id}/status`, { status })
}

/* ==================== 轮播图 ==================== */

/** 轮播图分页列表 */
export function getBannerPageApi(params: BannerQuery): Promise<PageResult<BannerItem>> {
  return http.get<PageResult<BannerItem>>(BANNER_URL, params)
}

/** 新增轮播图 */
export function createBannerApi(data: BannerPayload): Promise<string> {
  return http.post<string>(BANNER_URL, data)
}

/** 编辑轮播图 */
export function updateBannerApi(id: string, data: BannerPayload): Promise<void> {
  return http.put<void>(`${BANNER_URL}/${id}`, data)
}

/** 删除轮播图 */
export function deleteBannerApi(id: string): Promise<void> {
  return http.delete<void>(`${BANNER_URL}/${id}`)
}

/** 轮播图状态切换 */
export function updateBannerStatusApi(id: string, status: number): Promise<void> {
  return http.put<void>(`${BANNER_URL}/${id}/status`, { status })
}

/* ==================== 图片上传 ==================== */

/**
 * 上传单张图片。
 *
 * @param file 图片文件
 * @returns 图片访问地址与元信息
 */
export function uploadImageApi(file: File): Promise<UploadResult> {
  const formData = new FormData()
  formData.append('file', file)
  return http.upload<UploadResult>('/admin/upload/image', formData)
}
