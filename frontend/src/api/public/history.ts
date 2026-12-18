import { http } from '@/utils/request'
import type { PageResult } from '@/types/common'
import type { HistoryEventItem, HistoryEventQuery } from '@/types/history'

/**
 * 前台校史时间轴接口（/api/public/**，无需登录）。
 */

/** 时间轴事件分页列表（仅展示中的数据） */
export function getHistoryEventsApi(params: HistoryEventQuery): Promise<PageResult<HistoryEventItem>> {
  return http.get<PageResult<HistoryEventItem>>('/public/history-events', params)
}
