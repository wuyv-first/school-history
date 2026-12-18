import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import type { LoginResult, UserInfo } from '@/types/user'

/**
 * 用户状态仓库测试：登录态写入、角色 / 权限派生、退出清理。
 */
const { loginApiMock, getProfileApiMock } = vi.hoisted(() => ({
  loginApiMock: vi.fn(),
  getProfileApiMock: vi.fn()
}))

vi.mock('@/api/auth', () => ({
  loginApi: loginApiMock,
  registerApi: vi.fn(),
  logoutApi: vi.fn()
}))

vi.mock('@/api/user', () => ({
  getProfileApi: getProfileApiMock
}))

import { useUserStore } from '@/stores/user'

/** 超管用户信息 */
const adminInfo: UserInfo = {
  id: '1',
  username: 'admin',
  nickname: '超级管理员',
  avatar: null,
  roles: ['SUPER_ADMIN'],
  permissions: ['admin:article:add', 'admin:user:list']
}

/** 登录接口返回 */
const loginResult: LoginResult = {
  token: 'jwt-token',
  tokenType: 'Bearer',
  expiresIn: 7200,
  userInfo: adminInfo
}

describe('stores/user', () => {
  beforeEach(() => {
    localStorage.clear()
    setActivePinia(createPinia())
  })

  it('初始状态为未登录', () => {
    const store = useUserStore()
    expect(store.token).toBe('')
    expect(store.isLoggedIn).toBe(false)
    expect(store.userInfo).toBeNull()
    expect(store.roles).toEqual([])
    expect(store.permissions).toEqual([])
    expect(store.displayName).toBe('')
  })

  it('初始化时从 localStorage 恢复登录态', () => {
    localStorage.setItem('school_history_token', 'stored-token')
    localStorage.setItem('school_history_user', JSON.stringify(adminInfo))

    const store = useUserStore()
    expect(store.token).toBe('stored-token')
    expect(store.isLoggedIn).toBe(true)
    expect(store.isAdmin).toBe(true)
    expect(store.displayName).toBe('超级管理员')
  })

  it('登录成功后写入状态并持久化', async () => {
    loginApiMock.mockResolvedValue(loginResult)
    const store = useUserStore()

    await store.login({ username: 'admin', password: '123456' })

    expect(loginApiMock).toHaveBeenCalledWith({ username: 'admin', password: '123456' })
    expect(store.token).toBe('jwt-token')
    expect(store.userInfo).toEqual(adminInfo)
    expect(store.isAdmin).toBe(true)
    expect(localStorage.getItem('school_history_token')).toBe('jwt-token')
    expect(JSON.parse(String(localStorage.getItem('school_history_user')))).toMatchObject({ username: 'admin' })
  })

  it('登录失败不写入登录态', async () => {
    loginApiMock.mockRejectedValue(new Error('用户名或密码错误'))
    const store = useUserStore()

    await expect(store.login({ username: 'admin', password: 'wrong' })).rejects.toThrow('用户名或密码错误')
    expect(store.token).toBe('')
    expect(store.isLoggedIn).toBe(false)
    expect(localStorage.getItem('school_history_token')).toBeNull()
  })

  it('displayName 在昵称为空时回退用户名', () => {
    const store = useUserStore()
    store.setAuth({
      ...loginResult,
      userInfo: { ...adminInfo, nickname: null }
    })
    expect(store.displayName).toBe('admin')
  })

  it('普通用户不具备后台访问资格', () => {
    const store = useUserStore()
    store.setAuth({
      ...loginResult,
      userInfo: { ...adminInfo, roles: ['USER'], permissions: [] }
    })
    expect(store.isAdmin).toBe(false)
    expect(store.displayName).toBe('超级管理员')
  })

  it('hasRole / can 按角色与权限标识判定', () => {
    const store = useUserStore()
    store.setAuth(loginResult)

    expect(store.hasRole(['SUPER_ADMIN'])).toBe(true)
    expect(store.hasRole(['CONTENT_ADMIN'])).toBe(false)
    expect(store.can('admin:article:add')).toBe(true)
    expect(store.can('admin:article:delete')).toBe(false)
    expect(store.can()).toBe(true)
  })

  it('loadProfile 刷新用户信息并同步本地存储', async () => {
    getProfileApiMock.mockResolvedValue({ ...adminInfo, nickname: '新的昵称' })
    const store = useUserStore()

    await store.loadProfile()

    expect(store.displayName).toBe('新的昵称')
    expect(JSON.parse(String(localStorage.getItem('school_history_user')))).toMatchObject({ nickname: '新的昵称' })
  })

  it('退出登录清空内存与本地登录态', () => {
    const store = useUserStore()
    store.setAuth(loginResult)

    store.logout()

    expect(store.token).toBe('')
    expect(store.userInfo).toBeNull()
    expect(store.isLoggedIn).toBe(false)
    expect(localStorage.getItem('school_history_token')).toBeNull()
    expect(localStorage.getItem('school_history_user')).toBeNull()
  })
})
