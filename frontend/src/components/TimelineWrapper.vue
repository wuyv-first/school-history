<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import { createElement } from 'react'
import { createRoot } from 'react-dom/client'
import type { Root } from 'react-dom/client'
import HistoryTimeline from '@/components/react/HistoryTimeline'
import type { HistoryEventItem } from '@/types/history'

/**
 * React 时间轴的 Vue 桥接组件。
 *
 * <p>实现机制：</p>
 * <ol>
 *   <li>挂载：onMounted 时用 createRoot 在占位 div 上创建 React 根；</li>
 *   <li>更新：watch 深度监听 props，变化后重新调用 root.render，React 会做差异更新而不是重建实例；</li>
 *   <li>通信：把 Vue emit 包装成 React 回调，React 触发 onEventClick 时向上派发 event-click；</li>
 *   <li>卸载：onBeforeUnmount 调用 root.unmount 并释放引用，避免 React 实例与 DOM 残留造成内存泄漏。</li>
 * </ol>
 *
 * <p>对外表现与普通 Vue 组件一致：属性通过 props 传入，事件通过 @event-click 监听。</p>
 */
const props = defineProps<{
  /** 时间轴事件列表 */
  events: HistoryEventItem[]
  /** 外部高亮的事件ID（可选） */
  activeId?: string
}>()

const emit = defineEmits<{
  /** React 时间轴卡片被点击 */
  'event-click': [event: HistoryEventItem]
}>()

/** React 挂载容器 */
const containerRef = ref<HTMLDivElement | null>(null)
/** React 根实例，必须用 shallowRef，避免被 Vue 深度代理 */
const reactRoot = shallowRef<Root | null>(null)

/**
 * 将 React 的事件回调转成 Vue 自定义事件。
 *
 * @param event 被点击的时间轴事件
 */
function handleEventClick(event: HistoryEventItem): void {
  emit('event-click', event)
}

/**
 * 使用最新 props 渲染（或更新）React 组件。
 *
 * <p>每次 render 传入的是新 props 对象，React 依据 key / 引用做协调，
 * 已展开、已筛选的组件内部状态会被保留。</p>
 */
function renderReact(): void {
  if (!reactRoot.value) {
    return
  }
  reactRoot.value.render(
    createElement(HistoryTimeline, {
      events: props.events,
      activeId: props.activeId,
      onEventClick: handleEventClick
    })
  )
}

// props 深度监听：数组内元素被就地修改时也能同步到 React
watch(
  () => [props.events, props.activeId] as const,
  () => {
    renderReact()
  },
  { deep: true }
)

onMounted(() => {
  if (!containerRef.value) {
    return
  }
  reactRoot.value = createRoot(containerRef.value)
  renderReact()
})

onBeforeUnmount(() => {
  // 卸载 React 根：清理组件状态、事件与子 DOM，防止内存泄漏
  reactRoot.value?.unmount()
  reactRoot.value = null
})
</script>

<template>
  <div ref="containerRef" class="timeline-wrapper" />
</template>

<style scoped>
.timeline-wrapper {
  width: 100%;
}
</style>
