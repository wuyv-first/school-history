import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ElMessage } from 'element-plus'
import type { LoginResult } from '@/types/user'

/**
 * 登录页测试：表单渲染、必填 / 格式校验、提交成功跳转、登录失败不跳转。
 */
const { loginApiMock, routeState, routerReplaceMock } = vi.hoisted(() => ({
  loginApiMock: vi.fn(),
  routeState: { query: {} as Record<string, string> },
  routerReplaceMock: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRoute: () => routeState,
  useRouter: () => ({ replace: routerReplaceMock, push: vi.fn() })
}))

vi.mock('@/api/auth', () => ({
  loginApi: loginApiMock,
  registerApi: vi.fn(),
  logoutApi: vi.fn()
}))

import Login from '@/views/auth/Login.vue'

/** 后台角色登录返回 */
const adminLoginResult: LoginResult = {
  token: 'jwt-token',
  tokenType: 'Bearer',
  expiresIn: 7200,
  userInfo: {
    id: '1',
    username: 'admin',
    nickname: '超级管理员',
    avatar: null,
    roles: ['SUPER_ADMIN'],
    permissions: ['admin:article:add']
  }
}

/**
 * 挂载登录页，路由跳转与接口均使用替身。
 */
function mountLogin() {
  const pinia = createPinia()
  setActivePinia(pinia)
  return mount(Login, {
    global: {
      plugins: [pinia],
      stubs: {
        'router-link': { template: '<a><slot /></a>' }
      }
    }
  })
}

/**
 * 等待 Element Plus 表单校验与异步提交完成。
 *
 * <p>el-form-item 的错误态通过 refDebounced(100ms) 暴露，因此这里显式等待 >100ms。</p>
 */
async function settle(): Promise<void> {
  await flushPromises()
  await new Promise((resolve) => {
    setTimeout(resolve, 150)
  })
  await flushPromises()
}

describe('views/auth/Login', () => {
  beforeEach(() => {
    localStorage.clear()
    routeState.query = {}
    routerReplaceMock.mockReset()
    loginApiMock.mockReset()
  })

  it('渲染用户名 / 密码输入框与登录按钮', () => {
    const wrapper = mountLogin()

    expect(wrapper.find('.login-card__title').text()).toBe('校史馆后台管理')
    const inputs = wrapper.findAll('input')
    expect(inputs).toHaveLength(2)
    expect(inputs[0].attributes('placeholder')).toBe('请输入用户名')
    expect(inputs[1].attributes('placeholder')).toBe('请输入密码')
    expect(wrapper.findAll('button').some((button) => button.text().includes('登录'))).toBe(true)
  })

  it('空表单提交时触发必填校验，不调用登录接口', async () => {
    const wrapper = mountLogin()

    await wrapper.find('.login-card__submit').trigger('click')
    await settle()

    expect(wrapper.text()).toContain('请输入用户名')
    expect(wrapper.text()).toContain('请输入密码')
    expect(loginApiMock).not.toHaveBeenCalled()
    expect(routerReplaceMock).not.toHaveBeenCalled()
  })

  it('用户名格式不合法时给出格式提示', async () => {
    const wrapper = mountLogin()

    await wrapper.findAll('input')[0].setValue('ab')
    await wrapper.find('.login-card__submit').trigger('click')
    await settle()

    expect(wrapper.text()).toContain('用户名为 3-20 位字母、数字或下划线')
    expect(loginApiMock).not.toHaveBeenCalled()
  })

  it('密码长度不足时给出长度提示', async () => {
    const wrapper = mountLogin()

    await wrapper.findAll('input')[0].setValue('admin')
    await wrapper.findAll('input')[1].setValue('123')
    await wrapper.find('.login-card__submit').trigger('click')
    await settle()

    expect(wrapper.text()).toContain('密码长度为 6-32 位')
    expect(loginApiMock).not.toHaveBeenCalled()
  })

  it('登录成功后写入登录态并跳转后台首页', async () => {
    loginApiMock.mockResolvedValue(adminLoginResult)
    const successSpy = vi.spyOn(ElMessage, 'success').mockReturnValue({ close: () => undefined } as never)
    const wrapper = mountLogin()

    await wrapper.findAll('input')[0].setValue('admin')
    await wrapper.findAll('input')[1].setValue('123456')
    await wrapper.find('.login-card__submit').trigger('click')
    await settle()

    expect(loginApiMock).toHaveBeenCalledWith({ username: 'admin', password: '123456' })
    expect(successSpy).toHaveBeenCalledWith('登录成功')
    expect(routerReplaceMock).toHaveBeenCalledWith('/admin/dashboard')
    expect(localStorage.getItem('school_history_token')).toBe('jwt-token')
  })

  it('存在 redirect 参数时优先回跳原页面', async () => {
    loginApiMock.mockResolvedValue(adminLoginResult)
    routeState.query = { redirect: '/admin/users' }
    const wrapper = mountLogin()

    await wrapper.findAll('input')[0].setValue('admin')
    await wrapper.findAll('input')[1].setValue('123456')
    await wrapper.find('.login-card__submit').trigger('click')
    await settle()

    expect(routerReplaceMock).toHaveBeenCalledWith('/admin/users')
  })

  it('登录失败时不跳转且不写入登录态', async () => {
    loginApiMock.mockRejectedValue(new Error('用户名或密码错误'))
    const wrapper = mountLogin()

    await wrapper.findAll('input')[0].setValue('admin')
    await wrapper.findAll('input')[1].setValue('wrong-password')
    await wrapper.find('.login-card__submit').trigger('click')
    await settle()

    expect(routerReplaceMock).not.toHaveBeenCalled()
    expect(localStorage.getItem('school_history_token')).toBeNull()
  })
})
