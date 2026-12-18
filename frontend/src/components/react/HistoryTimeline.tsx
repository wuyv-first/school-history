import { useMemo, useState } from 'react'
import type { KeyboardEvent, MouseEvent, SyntheticEvent } from 'react'
import type { HistoryEventItem } from '@/types/history'
import './history-timeline.css'

/**
 * React 校史时间轴组件（跨框架微组件）。
 *
 * <p>设计要点：</p>
 * <ol>
 *   <li>纯展示型组件，数据与回调全部由 props 注入，不依赖任何路由 / 请求库，便于之后迁移或独立使用；</li>
 *   <li>按「年代」分组纵向排列，顶部年代按钮用于快速筛选取并定位；</li>
 *   <li>点击卡片展开详情（图片 + 完整文字），同时触发 onEventClick 供宿主监听。</li>
 * </ol>
 *
 * <p>该组件通过 createRoot 挂载在 Vue 页面中，见 TimelineWrapper.vue。</p>
 */

/** 组件 props 契约 */
export interface HistoryTimelineProps {
  /** 时间轴事件列表（父组件负责请求与排序前的原始数据） */
  events: HistoryEventItem[]
  /** 外部高亮的事件ID（可选，用于 Vue 侧联动） */
  activeId?: string
  /** 事件点击回调：点击卡片时触发 */
  onEventClick?: (event: HistoryEventItem) => void
}

/** 年代分组 */
interface EraGroup {
  /** 分组键，如 1950 */
  key: string
  /** 展示文案，如 1950—1959 */
  label: string
  /** 该年代下的事件（已按时间升序） */
  events: HistoryEventItem[]
}

/** 「全部」年代键 */
const ALL_ERA = 'all'

/**
 * 计算事件所属年代键（向下取整到十年）。
 *
 * @param year 事件年份
 */
function eraKeyOf(year: number): string {
  return String(Math.floor(year / 10) * 10)
}

/**
 * 年代展示文案。
 *
 * @param key 年代键
 */
function eraLabelOf(key: string): string {
  const start = Number(key)
  return `${start}—${start + 9}`
}

/**
 * 时间轴排序：年份升序 → 月份升序（无月份视为年初）→ 排序值升序。
 */
function compareEvent(left: HistoryEventItem, right: HistoryEventItem): number {
  if (left.year !== right.year) {
    return left.year - right.year
  }
  const leftMonth = left.month ?? 0
  const rightMonth = right.month ?? 0
  if (leftMonth !== rightMonth) {
    return leftMonth - rightMonth
  }
  return left.sort - right.sort
}

/** 简介折叠时展示的最大字符数 */
const SUMMARY_MAX_LENGTH = 46

/**
 * 生成折叠态简介。
 *
 * @param description 完整描述
 */
function summaryOf(description: string | null): string {
  if (!description) {
    return '暂无详细描述'
  }
  return description.length > SUMMARY_MAX_LENGTH
    ? `${description.slice(0, SUMMARY_MAX_LENGTH)}…`
    : description
}

/**
 * 校史时间轴组件。
 */
export default function HistoryTimeline({ events, activeId, onEventClick }: HistoryTimelineProps) {
  /** 当前选中的年代筛选（默认全部） */
  const [eraFilter, setEraFilter] = useState<string>(ALL_ERA)
  /** 当前展开的事件ID */
  const [expandedId, setExpandedId] = useState<string>('')

  /** 年代分组：仅在事件变化时重算 */
  const eras = useMemo<EraGroup[]>(() => {
    const sorted = [...events].sort(compareEvent)
    const grouped = new Map<string, HistoryEventItem[]>()
    sorted.forEach((event) => {
      const key = eraKeyOf(event.year)
      const list = grouped.get(key)
      if (list) {
        list.push(event)
      } else {
        grouped.set(key, [event])
      }
    })
    return Array.from(grouped.entries()).map(([key, list]) => ({
      key,
      label: eraLabelOf(key),
      events: list
    }))
  }, [events])

  /** 当前可见年代 */
  const visibleEras = useMemo<EraGroup[]>(
    () => (eraFilter === ALL_ERA ? eras : eras.filter((era) => era.key === eraFilter)),
    [eras, eraFilter]
  )

  /**
   * 点击卡片：展开 / 收起详情并通知宿主。
   *
   * @param event 被点击的事件
   */
  function handleCardClick(event: HistoryEventItem): void {
    setExpandedId((previous) => (previous === event.id ? '' : event.id))
    onEventClick?.(event)
  }

  /**
   * 键盘操作：回车 / 空格等同于点击，保证可访问性。
   */
  function handleCardKeyDown(event: KeyboardEvent<HTMLElement>, item: HistoryEventItem): void {
    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault()
      handleCardClick(item)
    }
  }

  /**
   * 阻止图片点击冒泡，避免预览时误触卡片折叠。
   */
  function stopPropagation(event: MouseEvent<HTMLImageElement>): void {
    event.stopPropagation()
  }

  /**
   * 图片加载失败时隐藏自身，避免展示破图与替代文字。
   */
  function hideBrokenImage(event: SyntheticEvent<HTMLImageElement>): void {
    event.currentTarget.style.display = 'none'
  }

  if (events.length === 0) {
    return (
      <div className="ht">
        <div className="ht-empty">
          <p className="ht-empty__title">暂无可展示的校史事件</p>
          <p className="ht-empty__desc">管理员在后台「大事记管理」中发布后，将在这里按年代呈现。</p>
        </div>
      </div>
    )
  }

  return (
    <div className="ht">
      <div className="ht-eras" role="tablist" aria-label="按年代筛选">
        <button
          type="button"
          role="tab"
          aria-selected={eraFilter === ALL_ERA}
          className={`ht-era${eraFilter === ALL_ERA ? ' is-active' : ''}`}
          onClick={() => setEraFilter(ALL_ERA)}
        >
          全部
          <span className="ht-era__count">{events.length}</span>
        </button>
        {eras.map((era) => (
          <button
            key={era.key}
            type="button"
            role="tab"
            aria-selected={eraFilter === era.key}
            className={`ht-era${eraFilter === era.key ? ' is-active' : ''}`}
            onClick={() => setEraFilter(era.key)}
          >
            {era.label}
            <span className="ht-era__count">{era.events.length}</span>
          </button>
        ))}
      </div>

      <div className="ht-body">
        {visibleEras.map((era) => (
          <section key={era.key} className="ht-era-group" aria-label={`${era.label} 年`}>
            <h3 className="ht-era-group__title">
              <span className="ht-era-group__badge">{era.label}</span>
              <span className="ht-era-group__line" aria-hidden="true" />
            </h3>

            <ol className="ht-list">
              {era.events.map((event) => {
                const isExpanded = expandedId === event.id
                const isActive = activeId === event.id
                return (
                  <li key={event.id} className="ht-item">
                    <span className="ht-item__axis" aria-hidden="true" />
                    <article
                      className={`ht-card${isExpanded ? ' is-expanded' : ''}${isActive ? ' is-active' : ''}`}
                      role="button"
                      tabIndex={0}
                      aria-expanded={isExpanded}
                      onClick={() => handleCardClick(event)}
                      onKeyDown={(keyboardEvent) => handleCardKeyDown(keyboardEvent, event)}
                    >
                      <header className="ht-card__header">
                        <span className="ht-card__time">
                          {event.year} 年{event.month ? ` ${event.month} 月` : ''}
                        </span>
                        <h4 className="ht-card__title">{event.title}</h4>
                        <span className="ht-card__toggle" aria-hidden="true">
                          {isExpanded ? '收起' : '展开'}
                        </span>
                      </header>

                      <p className="ht-card__summary">{summaryOf(event.description)}</p>

                      {isExpanded && (
                        <div className="ht-card__detail">
                          {event.imageUrl && (
                            <img
                              className="ht-card__image"
                              src={event.imageUrl}
                              alt={`${event.title} 配图`}
                              loading="lazy"
                              onClick={stopPropagation}
                              onError={hideBrokenImage}
                            />
                          )}
                          <p className="ht-card__desc">{event.description || '暂无详细描述'}</p>
                        </div>
                      )}
                    </article>
                  </li>
                )
              })}
            </ol>
          </section>
        ))}
      </div>
    </div>
  )
}
