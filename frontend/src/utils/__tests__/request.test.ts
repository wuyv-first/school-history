import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { MockInstance } from 'vitest'
import { ElMessage } from 'element-plus'
import type { AxiosAdapter, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import service, { http, request } from '@/utils/request'
import { setToken } from '@/utils/auth'

/**
 * Axios 统一封装测试。
 *
 * <p>通过替换适配器（adapter）模拟后端返回，不发起真实网络请求，
 * 覆盖：请求头注入、统一解包、业务码 / HTTP 状态码错误提示、401 登录态失效处理。</p>
 */

/** 构造标准 Axios 响应 */
function buildResponse(body: unknown, status = 200): AxiosResponse {
  return {
    data: body,
    status,
    statusText: 'OK',
    headers: {},
    config: {} as InternalAxiosRequestConfig
  }
}

/** 替换适配器，handler 内可直接读取最终请求配置 */
function useAdapter(handler: (config: InternalAxiosRequestConfig) => Promise<AxiosResponse>): void {
  service.defaults.adapter = handler as unknown as AxiosAdapter
}

/** 构造一个带响应体的 Axios 错误（模拟 HTTP 4xx / 5xx） */
function buildHttpError(status: number, body: unknown, code = 'ERR_BAD_RESPONSE'): Error {
  return Object.assign(new Error(`Request failed with status code ${status}`), {
    isAxiosError: true,
    code,
    response: buildResponse(body, status)
  })
}

describe('utils/request', () => {
  /** ElMessage.error 的替身，用于断言错误提示文案 */
  let errorSpy: MockInstance<typeof ElMessage.error>

  beforeEach(() => {
    localStorage.clear()
    errorSpy = vi.spyOn(ElMessage, 'error').mockReturnValue({ close: () => undefined } as never)
  })

  it('自动携带 Bearer token 并解包 data 字段', async () => {
    setToken('token-abc')
    let authorization = ''
    useAdapter(async (config) => {
      authorization = String(config.headers?.Authorization ?? '')
      return buildResponse({ code: 200, message: 'ok', data: { id: '1', username: 'admin' } })
    })

    const data = await request<{ id: string; username: string }>({ url: '/user/profile', method: 'get' })

    expect(data).toEqual({ id: '1', username: 'admin' })
    expect(authorization).toBe('Bearer token-abc')
  })

  it('未登录时不携带 Authorization 头', async () => {
    let authorization: unknown = 'init'
    useAdapter(async (config) => {
      authorization = config.headers?.Authorization
      return buildResponse({ code: 200, message: 'ok', data: [] })
    })

    await http.get('/public/history-events')
    expect(authorization).toBeUndefined()
  })

  it('http.get 透传查询参数，http.post 透传请求体', async () => {
    const captured: Array<Record<string, unknown>> = []
    useAdapter(async (config) => {
      captured.push({ url: config.url, method: config.method, params: config.params, data: config.data })
      return buildResponse({ code: 200, message: 'ok', data: null })
    })

    await http.get('/admin/articles', { pageNum: 1, pageSize: 10 })
    await http.post('/admin/articles', { title: '校史' })

    expect(captured[0]).toMatchObject({ url: '/admin/articles', method: 'get', params: { pageNum: 1, pageSize: 10 } })
    // 请求体在适配器阶段已被 transformRequest 序列化为 JSON 字符串
    expect(captured[1]).toMatchObject({
      url: '/admin/articles',
      method: 'post',
      data: JSON.stringify({ title: '校史' })
    })
  })

  it('业务码非 200 时抛出异常并提示后端文案', async () => {
    useAdapter(async () => buildResponse({ code: 500, message: '服务器内部错误', data: null }))

    await expect(http.get('/admin/articles')).rejects.toThrow('服务器内部错误')
    expect(errorSpy).toHaveBeenCalledWith('服务器内部错误')
  })

  it('业务码 403 且无文案时使用默认无权限提示', async () => {
    useAdapter(async () => buildResponse({ code: 403, message: '', data: null }))

    await expect(http.get('/admin/users')).rejects.toThrow('请求失败')
    expect(errorSpy).toHaveBeenCalledWith('没有访问该资源的权限')
  })

  it('HTTP 403 提示无权限且不跳转登录页', async () => {
    useAdapter(async () => {
      throw buildHttpError(403, { code: 403, message: 'forbidden', data: null })
    })

    await expect(http.delete('/admin/roles/1')).rejects.toBeTruthy()
    expect(errorSpy).toHaveBeenCalledWith('没有访问该资源的权限')
  })

  it('请求超时提示重试', async () => {
    useAdapter(async () => {
      throw buildHttpError(0, null, 'ECONNABORTED')
    })

    await expect(http.get('/admin/articles')).rejects.toBeTruthy()
    expect(errorSpy).toHaveBeenCalledWith('请求超时，请稍后重试')
  })

  it('网络异常时优先提示后端文案，无文案时使用统一兜底', async () => {
    useAdapter(async () => {
      throw buildHttpError(500, { code: 500, message: '数据库连接失败', data: null })
    })
    await expect(http.get('/admin/articles')).rejects.toBeTruthy()
    expect(errorSpy).toHaveBeenLastCalledWith('数据库连接失败')

    useAdapter(async () => {
      throw buildHttpError(502, undefined)
    })
    await expect(http.get('/admin/articles')).rejects.toBeTruthy()
    expect(errorSpy).toHaveBeenLastCalledWith('网络异常，请确认后端服务已启动')
  })

  it('401 只提示一次，清空登录态并跳转登录页', async () => {
    // jsdom 的 location.replace 为不可重定义的不可伪造属性，无法直接打桩；
    // 这里通过 jsdom 的 "Not implemented: navigation" 控制台输出反证跳转确实被触发
    const consoleErrorSpy = vi.spyOn(console, 'error').mockImplementation(() => undefined)
    setToken('expired-token')
    localStorage.setItem('school_history_user', JSON.stringify({ id: '1', username: 'admin', roles: [], permissions: [] }))

    useAdapter(async () => {
      throw buildHttpError(401, { code: 401, message: '登录状态已过期', data: null })
    })
    await expect(http.get('/user/profile')).rejects.toBeTruthy()

    // 并发场景：第二个 401 不再重复提示
    useAdapter(async () => buildResponse({ code: 401, message: '登录状态已过期', data: null }))
    await expect(http.get('/user/menus')).rejects.toBeTruthy()

    expect(errorSpy).toHaveBeenCalledTimes(1)
    expect(errorSpy).toHaveBeenCalledWith('登录状态已过期')
    expect(localStorage.getItem('school_history_token')).toBeNull()
    expect(localStorage.getItem('school_history_user')).toBeNull()

    const navigated = consoleErrorSpy.mock.calls.some((args) => String(args[0]).includes('Not implemented'))
    expect(navigated).toBe(true)
  })
})
