import { http } from '@/utils/request'
import type { PublicConfig } from '@/types/client'

/**
 * 前台站点配置接口（/api/public/config，无需登录）。
 */

/** 站点公开配置：站点名称、简介、联系方式、备案号等 */
export function getPublicConfigApi(): Promise<PublicConfig> {
  return http.get<PublicConfig>('/public/config')
}
