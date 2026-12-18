<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import TimelineWrapper from '@/components/TimelineWrapper.vue'
import { getHistoryEventsApi } from '@/api/public/history'
import type { HistoryEventItem } from '@/types/history'
import { formatDateTime } from '@/utils/format'

/**
 * 校史沿革页面。
 *
 * <p>数据来自公开接口 GET /api/public/history-events（只返回展示中的事件），
 * 时间轴本身由 React 组件渲染，经 TimelineWrapper 桥接嵌入，Vue 侧监听
 * @event-click 展示「最近查看」面板，验证跨框架事件双向通畅。</p>
 */
const loading = ref<boolean>(false)
const errorMessage = ref<string>('')
const events = ref<HistoryEventItem[]>([])
const activeId = ref<string>('')
const selectedEvent = ref<HistoryEventItem | null>(null)

/** 事件总数 */
const eventTotal = computed<number>(() => events.value.length)

/** 年代跨度，如 1958—2020 */
const yearRange = computed<string>(() => {
  if (events.value.length === 0) {
    return ''
  }
  const years = events.value.map((event) => event.year)
  return `${Math.min(...years)}—${Math.max(...years)}`
})

/** 最近查看事件的时间文案 */
const selectedTime = computed<string>(() => {
  const event = selectedEvent.value
  if (!event) {
    return ''
  }
  return `${event.year} 年${event.month ? ` ${event.month} 月` : ''}`
})

/** 加载时间轴数据 */
async function loadEvents(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    // 课程设计数据量有限，一次取满 100 条，前端按年代分组
    const result = await getHistoryEventsApi({ pageNum: 1, pageSize: 100 })
    events.value = result.records
  } catch {
    errorMessage.value = '校史数据加载失败，请确认后端服务已启动后重试'
  } finally {
    loading.value = false
  }
}

/**
 * 接收 React 时间轴派发的事件。
 *
 * @param event 被点击的历史事件
 */
function handleEventClick(event: HistoryEventItem): void {
  selectedEvent.value = event
  activeId.value = event.id
}

onMounted(() => {
  void loadEvents()
})
</script>

<template>
  <section class="history">
    <header class="history__hero">
      <div>
        <h1 class="history__title">校史沿革</h1>
        <p class="history__desc">
          沿着时间轴回望学校发展历程：从建校、迁址到更名与跨越，每一个节点都由校友与管理老师共同记录。
        </p>
      </div>
      <div class="history__meta">
        <span class="history__meta-item">共 {{ eventTotal }} 个事件</span>
        <span v-if="yearRange" class="history__meta-item">年代跨度 {{ yearRange }}</span>
      </div>
    </header>

    <el-skeleton v-if="loading" :rows="8" animated />

    <el-result
      v-else-if="errorMessage"
      icon="error"
      title="加载失败"
      :sub-title="errorMessage"
    >
      <template #extra>
        <el-button type="primary" @click="loadEvents">重新加载</el-button>
      </template>
    </el-result>

    <el-empty v-else-if="eventTotal === 0" description="暂无校史事件，敬请期待" />

    <div v-else class="history__layout">
      <div class="history__timeline">
        <!-- React 时间轴通过 Vue 桥接组件挂载，事件通过 @event-click 回传 -->
        <TimelineWrapper :events="events" :active-id="activeId" @event-click="handleEventClick" />
      </div>

      <aside class="history__aside">
        <h2 class="history__aside-title">最近查看</h2>
        <template v-if="selectedEvent">
          <p class="history__aside-time">{{ selectedTime }}</p>
          <h3 class="history__aside-name">{{ selectedEvent.title }}</h3>
          <el-image
            v-if="selectedEvent.imageUrl"
            :src="selectedEvent.imageUrl"
            fit="cover"
            class="history__aside-image"
          >
            <template #error>
              <span class="history__aside-image-fallback">配图暂不可用</span>
            </template>
          </el-image>
          <p class="history__aside-text">{{ selectedEvent.description || '暂无详细描述' }}</p>
          <p class="history__aside-updated">更新于 {{ formatDateTime(selectedEvent.updateTime) }}</p>
        </template>
        <p v-else class="history__aside-empty">点击左侧任意时间轴卡片，这里会同步显示该事件的详情。</p>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.history {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.history__hero {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.history__title {
  margin: 0 0 10px;
  font-size: 28px;
  letter-spacing: 2px;
}

.history__desc {
  max-width: 640px;
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
  line-height: 1.8;
}

.history__meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 0 0 auto;
}

.history__meta-item {
  padding: 5px 12px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 999px;
  font-size: 13px;
  text-align: center;
}

.history__layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 20px;
  align-items: start;
}

.history__aside {
  position: sticky;
  top: 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 20px;
  background: #fff;
  border: 1px solid #eae4da;
  border-radius: 12px;
}

.history__aside-title {
  margin: 0;
  padding-bottom: 10px;
  border-bottom: 1px solid #eae4da;
  font-size: 15px;
  color: #2f2f2f;
}

.history__aside-time {
  margin: 4px 0 0;
  color: #8c1c13;
  font-size: 13px;
  font-weight: 600;
}

.history__aside-name {
  margin: 0;
  font-size: 16px;
  line-height: 1.5;
}

.history__aside-image {
  width: 100%;
  max-height: 160px;
  border-radius: 8px;
}

.history__aside-image-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 72px;
  border-radius: 8px;
  background: #f3efe8;
  color: #a5a5a5;
  font-size: 12px;
}

.history__aside-text {
  margin: 0;
  color: #6b6b6b;
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.history__aside-updated {
  margin: 4px 0 0;
  color: #a5a5a5;
  font-size: 12px;
}

.history__aside-empty {
  margin: 0;
  color: #8a8a8a;
  font-size: 13px;
  line-height: 1.8;
}

@media (max-width: 1024px) {
  .history__layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .history__aside {
    position: static;
  }

  .history__hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .history__meta {
    flex-direction: row;
  }
}
</style>
