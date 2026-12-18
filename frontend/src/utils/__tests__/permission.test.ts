import { describe, expect, it } from 'vitest'
import { hasAnyRole, hasPermission, isAdminRole } from '@/utils/permission'

/**
 * 角色 / 权限判定工具测试（路由守卫与按钮级权限共用）。
 */
describe('utils/permission', () => {
  it('未声明所需角色时视为通过', () => {
    expect(hasAnyRole(['USER'])).toBe(true)
    expect(hasAnyRole(['USER'], [])).toBe(true)
  })

  it('命中任意角色即通过', () => {
    expect(hasAnyRole(['SUPER_ADMIN', 'USER'], ['SUPER_ADMIN'])).toBe(true)
  })

  it('角色不匹配时拒绝', () => {
    expect(hasAnyRole(['USER'], ['SUPER_ADMIN', 'CONTENT_ADMIN'])).toBe(false)
  })

  it('权限标识为空时视为通过', () => {
    expect(hasPermission([], undefined)).toBe(true)
    expect(hasPermission([], '')).toBe(true)
  })

  it('权限标识命中 / 未命中', () => {
    expect(hasPermission(['admin:article:add'], 'admin:article:add')).toBe(true)
    expect(hasPermission(['admin:article:add'], 'admin:article:delete')).toBe(false)
  })

  it('后台角色判定只认内容管理员与超管', () => {
    expect(isAdminRole(['SUPER_ADMIN'])).toBe(true)
    expect(isAdminRole(['CONTENT_ADMIN'])).toBe(true)
    expect(isAdminRole(['USER'])).toBe(false)
    expect(isAdminRole([])).toBe(false)
  })
})
