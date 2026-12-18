/**
 * 通用接口结构定义，与后端 common/result 包保持一一对应。
 */

/** 统一返回体：{ code, message, data } */
export interface ApiResult<T> {
  /** 业务状态码：200 表示成功 */
  code: number
  /** 提示信息 */
  message: string
  /** 业务数据，失败时为 null */
  data: T
}

/** 统一分页结构 */
export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
}

/** 分页查询基类 */
export interface PageQuery {
  pageNum?: number
  pageSize?: number
  keyword?: string
}

/** 内容状态：1-展示/启用 0-隐藏/停用 */
export type VisibleStatus = 0 | 1
