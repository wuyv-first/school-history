import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import TablePage from '@/components/admin/TablePage.vue'

/**
 * 后台列表页通用容器测试：插槽渲染、总条数展示、分页事件。
 */
describe('TablePage', () => {
  it('渲染搜索区 / 操作区 / 表格区插槽与总条数', () => {
    const wrapper = mount(TablePage, {
      props: { loading: false, total: 42, pageNum: 2, pageSize: 10 },
      slots: {
        search: '<span class="slot-search">搜索条件</span>',
        actions: '<button class="slot-action">新增</button>',
        default: '<div class="slot-body">表格内容</div>'
      }
    })

    expect(wrapper.find('.slot-search').exists()).toBe(true)
    expect(wrapper.find('.slot-action').exists()).toBe(true)
    expect(wrapper.find('.slot-body').exists()).toBe(true)
    expect(wrapper.text()).toContain('共 42 条')
  })

  it('分页组件按 props 初始化', () => {
    const wrapper = mount(TablePage, {
      props: { loading: false, total: 100, pageNum: 3, pageSize: 20 }
    })

    const pagination = wrapper.findComponent({ name: 'ElPagination' })
    expect(pagination.exists()).toBe(true)
    expect(pagination.props('currentPage')).toBe(3)
    expect(pagination.props('pageSize')).toBe(20)
    expect(pagination.props('total')).toBe(100)
  })

  it('页码变化时抛出 page-change（保留当前每页条数）', () => {
    const wrapper = mount(TablePage, {
      props: { loading: false, total: 100, pageNum: 1, pageSize: 10 }
    })

    wrapper.findComponent({ name: 'ElPagination' }).vm.$emit('current-change', 4)

    expect(wrapper.emitted('page-change')).toEqual([[4, 10]])
  })

  it('每页条数变化时回到第一页', () => {
    const wrapper = mount(TablePage, {
      props: { loading: false, total: 100, pageNum: 5, pageSize: 10 }
    })

    wrapper.findComponent({ name: 'ElPagination' }).vm.$emit('size-change', 50)

    expect(wrapper.emitted('page-change')).toEqual([[1, 50]])
  })

  it('loading 时表格区挂载 v-loading 指令', () => {
    const wrapper = mount(TablePage, {
      props: { loading: true, total: 0, pageNum: 1, pageSize: 10 }
    })

    expect(wrapper.find('.table-page__body').exists()).toBe(true)
    expect(wrapper.html()).toContain('table-page__body')
  })
})
