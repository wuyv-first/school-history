import { beforeEach, describe, expect, it } from 'vitest'
import {
  clearAuthStorage,
  getStoredUser,
  getToken,
  removeStoredUser,
  removeToken,
  setStoredUser,
  setToken
} from '@/utils/auth'
import type { UserInfo } from '@/types/user'

/** 测试用户 */
const user: UserInfo = {
  id: '1',
  username: 'admin',
  nickname: '超级管理员',
  avatar: null,
  roles: ['SUPER_ADMIN'],
  permissions: ['admin:article:add']
}

/**
 * 登录态本地存储测试。
 */
describe('utils/auth', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('token 读写删', () => {
    expect(getToken()).toBe('')
    setToken('token-123')
    expect(getToken()).toBe('token-123')
    expect(localStorage.getItem('school_history_token')).toBe('token-123')
    removeToken()
    expect(getToken()).toBe('')
  })

  it('用户信息读写删', () => {
    expect(getStoredUser()).toBeNull()
    setStoredUser(user)
    expect(getStoredUser()).toEqual(user)
    removeStoredUser()
    expect(getStoredUser()).toBeNull()
  })

  it('本地用户数据损坏时返回 null 并清理脏数据', () => {
    localStorage.setItem('school_history_user', '{not-json}')
    expect(getStoredUser()).toBeNull()
    expect(localStorage.getItem('school_history_user')).toBeNull()
  })

  it('clearAuthStorage 同时清空 token 与用户信息', () => {
    setToken('t')
    setStoredUser(user)
    clearAuthStorage()
    expect(getToken()).toBe('')
    expect(getStoredUser()).toBeNull()
  })
})
