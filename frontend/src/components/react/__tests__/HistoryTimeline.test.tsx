import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import HistoryTimeline from '@/components/react/HistoryTimeline'
import type { HistoryEventItem } from '@/types/history'

/**
 * React 校史时间轴组件测试：渲染、年代筛选、展开详情、事件回调与空数据。
 */
function buildEvent(
  id: string,
  year: number,
  title: string,
  extra: Partial<HistoryEventItem> = {}
): HistoryEventItem {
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
    updateTime: '2026-12-15T10:00:00',
    ...extra
  }
}

/** 三个事件，覆盖两个年代，用于校验分组与筛选 */
const events: HistoryEventItem[] = [
  buildEvent('1', 1950, '建校', { month: 3, sort: 1, description: '学校正式建校，开启办学历史。' }),
  buildEvent('2', 1990, '新校区落成', { month: 9, sort: 2 }),
  buildEvent('3', 1995, '校史馆开馆', { month: 5, sort: 1 })
]

afterEach(() => {
  cleanup()
})

describe('HistoryTimeline', () => {
  it('空数据时展示空态提示', () => {
    render(<HistoryTimeline events={[]} />)
    expect(screen.getByText('暂无可展示的校史事件')).toBeTruthy()
  })

  it('按年代分组渲染事件卡片与数量', () => {
    const { container } = render(<HistoryTimeline events={events} />)

    expect(container.querySelectorAll('.ht-era-group')).toHaveLength(2)
    expect(container.querySelectorAll('.ht-card')).toHaveLength(3)
    // 年代既出现在筛选按钮上，也出现在分组标题上
    expect(screen.getAllByText('1950—1959').length).toBeGreaterThan(0)
    expect(screen.getAllByText('1990—1999').length).toBeGreaterThan(0)
    // 顶部年代按钮：全部 + 两个年代
    expect(screen.getAllByRole('tab')).toHaveLength(3)
  })

  it('事件按年份升序排列', () => {
    const { container } = render(<HistoryTimeline events={[...events].reverse()} />)
    const titles = Array.from(container.querySelectorAll('.ht-card__title')).map((item) => item.textContent)
    expect(titles).toEqual(['建校', '新校区落成', '校史馆开馆'])
  })

  it('点击年代按钮只看该年代的事件', () => {
    const { container } = render(<HistoryTimeline events={events} />)

    fireEvent.click(screen.getByRole('tab', { name: /1990—1999/ }))

    expect(container.querySelectorAll('.ht-era-group')).toHaveLength(1)
    expect(container.querySelectorAll('.ht-card')).toHaveLength(2)
    expect(screen.queryByText('建校')).toBeNull()
  })

  it('点击「全部」恢复所有年代', () => {
    const { container } = render(<HistoryTimeline events={events} />)

    fireEvent.click(screen.getByRole('tab', { name: /1990—1999/ }))
    fireEvent.click(screen.getByRole('tab', { name: /全部/ }))

    expect(container.querySelectorAll('.ht-card')).toHaveLength(3)
  })

  it('点击卡片展开详情，再次点击收起', () => {
    const { container } = render(<HistoryTimeline events={events} />)
    const card = container.querySelectorAll('.ht-card')[0]

    fireEvent.click(card)
    expect(card.className).toContain('is-expanded')
    expect(card.getAttribute('aria-expanded')).toBe('true')
    expect(container.querySelector('.ht-card__desc')?.textContent).toBe('学校正式建校，开启办学历史。')

    fireEvent.click(card)
    expect(card.className).not.toContain('is-expanded')
    expect(container.querySelector('.ht-card__desc')).toBeNull()
  })

  it('点击卡片触发 onEventClick 并回传事件', () => {
    const onEventClick = vi.fn()
    const { container } = render(<HistoryTimeline events={events} onEventClick={onEventClick} />)

    fireEvent.click(container.querySelectorAll('.ht-card')[1])

    expect(onEventClick).toHaveBeenCalledTimes(1)
    expect(onEventClick.mock.calls[0][0]).toMatchObject({ id: '2', title: '新校区落成' })
  })

  it('键盘回车与空格等同点击（可访问性）', () => {
    const onEventClick = vi.fn()
    const { container } = render(<HistoryTimeline events={events} onEventClick={onEventClick} />)
    const card = container.querySelectorAll('.ht-card')[0]

    fireEvent.keyDown(card, { key: 'Enter' })
    fireEvent.keyDown(card, { key: ' ' })
    fireEvent.keyDown(card, { key: 'a' })

    expect(onEventClick).toHaveBeenCalledTimes(2)
  })

  it('activeId 命中的卡片带高亮类名', () => {
    const { container } = render(<HistoryTimeline events={events} activeId="2" />)
    const cards = container.querySelectorAll('.ht-card')
    expect(cards[1].className).toContain('is-active')
    expect(cards[0].className).not.toContain('is-active')
  })

  it('描述过长时折叠展示省略号，描述为空展示兜底文案', () => {
    const longText =
      '这是一段用于校验折叠逻辑的超长校史描述文字，学校在建校初期经历了迁址、合并、扩建等多个重要阶段，' +
      '每一段经历都记录在校史档案中，并在此处用于验证简介折叠与省略号的展示效果。'
    const { container } = render(
      <HistoryTimeline
        events={[buildEvent('1', 2000, '长描述事件', { description: longText }), buildEvent('2', 2001, '空描述事件', { description: null })]}
      />
    )
    const summaries = Array.from(container.querySelectorAll('.ht-card__summary')).map((item) => item.textContent)
    expect(summaries[0]?.endsWith('…')).toBe(true)
    expect(summaries[0]?.length).toBeLessThanOrEqual(47)
    expect(summaries[1]).toBe('暂无详细描述')
  })

  it('展开时渲染配图，点击配图不会收起卡片', () => {
    const { container } = render(
      <HistoryTimeline events={[buildEvent('1', 2000, '带图事件', { imageUrl: 'http://img/1.png' })]} />
    )
    const card = container.querySelector('.ht-card')

    fireEvent.click(card as Element)
    const image = container.querySelector('.ht-card__image') as HTMLImageElement
    expect(image).toBeTruthy()
    expect(image.getAttribute('src')).toBe('http://img/1.png')
    expect(image.getAttribute('alt')).toBe('带图事件 配图')

    // 配图点击阻断冒泡：卡片保持展开
    fireEvent.click(image)
    expect(card?.className).toContain('is-expanded')

    // 图片加载失败时隐藏自身
    fireEvent.error(image)
    expect(image.style.display).toBe('none')
  })
})
