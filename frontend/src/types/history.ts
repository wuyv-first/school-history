/**
 * 校史时间轴（前台公开）类型，与后端 HistoryEventVO 对齐。
 */
import type { PageQuery } from '@/types/common'

/** 时间轴事件 */
export interface HistoryEventItem {
  /** 事件ID（后端 Long 序列化为字符串） */
  id: string
  /** 事件年份 */
  year: number
  /** 事件月份，可为空 */
  month: number | null
  /** 事件标题 */
  title: string
  /** 事件详细描述 */
  description: string | null
  /** 事件配图地址 */
  imageUrl: string | null
  /** 同年份内排序值 */
  sort: number
  /** 状态：1-展示 0-隐藏 */
  status: number
  createTime: string
  updateTime: string
}

/** 时间轴分页查询参数 */
export interface HistoryEventQuery extends PageQuery {
  year?: number
}
