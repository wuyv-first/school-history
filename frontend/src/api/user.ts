import { http } from '@/utils/request'
import type { UploadResult } from '@/types/content'
import type { PasswordUpdatePayload, ProfileUpdatePayload } from '@/types/client'
import type { UserInfo } from '@/types/user'

/**
 * 当前登录用户相关接口（/api/user/**）。
 */

/** 获取当前登录用户信息（含角色与权限码） */
export function getProfileApi(): Promise<UserInfo> {
  return http.get<UserInfo>('/user/profile')
}

/** 修改本人资料（昵称 / 邮箱 / 手机号 / 头像） */
export function updateProfileApi(data: ProfileUpdatePayload): Promise<void> {
  return http.put<void>('/user/profile', data)
}

/** 修改本人密码（需校验旧密码，成功后需重新登录） */
export function changePasswordApi(data: PasswordUpdatePayload): Promise<void> {
  return http.put<void>('/user/password', data)
}

/**
 * 上传用户图片（头像 / 投稿附件）。
 *
 * @param file 图片文件
 * @returns 图片访问地址与元信息
 */
export function uploadUserImageApi(file: File): Promise<UploadResult> {
  const formData = new FormData()
  formData.append('file', file)
  return http.upload<UploadResult>('/user/upload/image', formData)
}
