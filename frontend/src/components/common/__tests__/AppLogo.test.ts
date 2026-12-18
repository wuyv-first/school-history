import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import AppLogo from '@/components/common/AppLogo.vue'

/**
 * 站点标识组件测试：前后台布局共用的品牌标识。
 */
describe('AppLogo', () => {
  it('渲染标识文字与首页链接', () => {
    const wrapper = mount(AppLogo, {
      global: { stubs: { 'router-link': { props: ['to'], template: '<a :href="to"><slot /></a>' } } }
    })

    expect(wrapper.text()).toContain('史')
    expect(wrapper.text()).toContain('校史馆')
    expect(wrapper.find('a').attributes('href')).toBe('/')
  })
})
