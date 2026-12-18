import axios, { AxiosError, type AxiosInstance, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import 'element-plus/es/components/message/style/css'
import type { ApiResult } from '@/types/common'
import { clearAuthStorage, getToken } from '@/utils/auth'

/**
 * Axios 统一封装。
 *
 * <p>职责：</p>
 * <ol>
 *   <li>请求拦截：自动携带 <code>Authorization: Bearer token</code>；</li>
 *   <li>响应拦截：按后端统一返回体解包，业务码非 200 统一提示；</li>
 *   <li>401：清除登录态并跳转登录页（带 redirect 回跳参数），401 只提示一次；</li>
 *   <li>403：提示无权限，不跳转，避免把"按钮越权"放大成页面跳转。</li>
 * </ol>
 */

/** 业务成功码 */
const SUCCESS_CODE = 200

/** 未登录 / token 失效 */
const UNAUTHORIZED_CODE = 401

/** 无权限 */
const FORBIDDEN_CODE = 403

/** 防止并发请求同时弹 401 提示 */
let hasHandledUnauthorized = false

/** 网络异常统一文案 */
const NETWORK_ERROR_MESSAGE = '网络异常，请确认后端服务已启动'

const service: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

service.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (response: AxiosResponse<ApiResult<unknown>>) => {
    const body = response.data
    if (body.code === SUCCESS_CODE) {
      return response
    }
    if (body.code === UNAUTHORIZED_CODE) {
      handleUnauthorized(body.message)
    } else if (body.code === FORBIDDEN_CODE) {
      ElMessage.error(body.message || '没有访问该资源的权限')
    } else {
      ElMessage.error(body.message || '请求失败')
    }
    return Promise.reject(new Error(body.message || '请求失败'))
  },
  (error: AxiosError<ApiResult<unknown>>) => {
    const status = error.response?.status
    if (status === UNAUTHORIZED_CODE) {
      handleUnauthorized(error.response?.data?.message)
    } else if (status === FORBIDDEN_CODE) {
      ElMessage.error('没有访问该资源的权限')
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试')
    } else {
      ElMessage.error(error.response?.data?.message || NETWORK_ERROR_MESSAGE)
    }
    return Promise.reject(error)
  }
)

/**
 * 统一处理登录态失效：清空本地登录态并跳转登录页，回跳地址取当前页。
 */
function handleUnauthorized(message?: string): void {
  if (hasHandledUnauthorized) {
    return
  }
  hasHandledUnauthorized = true
  ElMessage.error(message || '登录状态已过期，请重新登录')
  clearAuthStorage()
  const current = `${window.location.pathname}${window.location.search}`
  const redirect = current.startsWith('/login') ? '' : `?redirect=${encodeURIComponent(current)}`
  // 使用整页跳转，确保 Pinia / 内存状态一并重置，避免脏状态残留
  window.location.replace(`/login${redirect}`)
}

/**
 * 发起请求并解包 data 字段。
 *
 * @param config axios 请求配置
 * @returns 业务数据
 */
export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await service.request<ApiResult<T>>(config)
  return response.data.data
}

/** 常用方法快捷封装，泛型 T 为解包后的业务数据类型 */
export const http = {
  get: <T>(url: string, params?: object): Promise<T> =>
    request<T>({ url, method: 'get', params }),
  post: <T>(url: string, data?: unknown): Promise<T> => request<T>({ url, method: 'post', data }),
  put: <T>(url: string, data?: unknown): Promise<T> => request<T>({ url, method: 'put', data }),
  delete: <T>(url: string, params?: object): Promise<T> =>
    request<T>({ url, method: 'delete', params }),
  /** 文件上传：由调用方传入 FormData，Content-Type 交给浏览器自动补全 boundary */
  upload: <T>(url: string, formData: FormData): Promise<T> =>
    request<T>({ url, method: 'post', data: formData, headers: { 'Content-Type': 'multipart/form-data' } })
}

export default service
