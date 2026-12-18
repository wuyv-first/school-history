/**
 * 展示层格式化工具。
 */

/**
 * 格式化后端 LocalDateTime。
 *
 * <p>后端 LocalDateTime 走 Jackson JavaTimeModule 默认序列化，形如 2026-12-15T15:07:16；
 * 页面统一展示为「YYYY-MM-DD HH:mm:ss」，空值显示占位符。</p>
 *
 * @param value 时间字符串
 * @param placeholder 空值占位符，默认「—」
 * @returns 格式化后的时间
 */
export function formatDateTime(value: string | null | undefined, placeholder = '—'): string {
  if (!value) {
    return placeholder
  }
  return value.replace('T', ' ')
}
