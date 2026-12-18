import { describe, expect, it } from 'vitest'
import { formatDateTime } from '@/utils/format'

/**
 * 展示层时间格式化工具测试。
 */
describe('formatDateTime', () => {
  it('空值返回默认占位符', () => {
    expect(formatDateTime(null)).toBe('—')
    expect(formatDateTime(undefined)).toBe('—')
    expect(formatDateTime('')).toBe('—')
  })

  it('支持自定义占位符', () => {
    expect(formatDateTime(null, '暂无')).toBe('暂无')
  })

  it('把后端 LocalDateTime 的 T 分隔符换成空格', () => {
    expect(formatDateTime('2026-12-15T15:07:16')).toBe('2026-12-15 15:07:16')
  })

  it('已是展示格式时原样返回', () => {
    expect(formatDateTime('2026-12-15 15:07:16')).toBe('2026-12-15 15:07:16')
  })
})
