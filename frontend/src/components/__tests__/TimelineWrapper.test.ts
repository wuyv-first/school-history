import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import TimelineWrapper from '@/components/TimelineWrapper.vue'
import type { HistoryEventItem } from '@/types/history'

/**
 * React → Vue 桥接组件测试：挂载渲染、props 同步、事件透传、卸载清理。
 */
function buildEvent(id: string, year: number, title: string): HistoryEventItem {
  return {
    id,
    year,
    month: null,
    title,
    description: `${title}的描述`,
    imageUrl: null,
    sort: 1,
    status: 1,
    createTime: '2026-12-15T10:00:00',
    updateTime: '2026-12-15T10:00:00'
  }
}

/** 等待 React 的调度任务（宏任务）执行完成 */
function flushReact(): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, 0)
  })
}

describe('TimelineWrapper', () => {
  it('挂载后渲染 React 时间轴内容', async () => {
    const wrapper = mount(TimelineWrapper, {
      props: { events: [buildEvent('1', 1950, '建校')] }
    })
    await flushReact()

    expect(wrapper.find('.timeline-wrapper').exists()).toBe(true)
    expect(wrapper.html()).toContain('1950—1959')
    expect(wrapper.html()).toContain('建校')
    wrapper.unmount()
  })

  it('props 变化后 React 组件同步更新', async () => {
    const wrapper = mount(TimelineWrapper, {
      props: { events: [buildEvent('1', 1950, '建校')] }
    })
    await flushReact()

    await wrapper.setProps({ events: [buildEvent('1', 1950, '建校'), buildEvent('2', 2001, '百年校庆')] })
    await flushReact()

    expect(wrapper.html()).toContain('百年校庆')
    expect(wrapper.html()).toContain('2000—2009')
    wrapper.unmount()
  })

  it('数组内元素被就地修改时也能同步（深度监听）', async () => {
    const events = [buildEvent('1', 1950, '建校')]
    const wrapper = mount(TimelineWrapper, { props: { events } })
    await flushReact()

    events.push(buildEvent('2', 2010, '新校区启用'))
    await wrapper.setProps({ events: [...events] })
    await flushReact()

    expect(wrapper.html()).toContain('新校区启用')
    wrapper.unmount()
  })

  it('React 内部点击事件通过 event-click 抛给 Vue 使用方', async () => {
    const wrapper = mount(TimelineWrapper, {
      props: { events: [buildEvent('1', 1950, '建校')] }
    })
    await flushReact()

    const card = wrapper.find('.ht-card')
    await card.trigger('click')
    await flushReact()

    const emitted = wrapper.emitted('event-click')
    expect(emitted).toBeTruthy()
    expect(emitted?.[0][0]).toMatchObject({ id: '1', title: '建校' })
    wrapper.unmount()
  })

  it('卸载时销毁 React 根，容器内容被清理且不抛错', async () => {
    const wrapper = mount(TimelineWrapper, {
      props: { events: [buildEvent('1', 1950, '建校')] }
    })
    await flushReact()

    const container = wrapper.find('.timeline-wrapper').element as HTMLElement
    expect(container.childElementCount).toBeGreaterThan(0)

    expect(() => wrapper.unmount()).not.toThrow()
    expect(container.childElementCount).toBe(0)
  })
})
