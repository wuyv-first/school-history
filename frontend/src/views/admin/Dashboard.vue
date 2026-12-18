<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getStatisticsApi } from '@/api/admin/system'
import type { AdminStatistics } from '@/types/system'
import { useUserStore } from '@/stores/user'

/**
 * 数据概览。
 *
 * <p>接口：GET /api/admin/statistics（内容管理员及以上）。
 * 展示内容量、审核待办与账号规模三类核心指标，并提供待办快捷入口。</p>
 */
const router = useRouter()
const userStore = useUserStore()

const loading = ref<boolean>(false)
const errorMessage = ref<string>('')
const statistics = ref<AdminStatistics | null>(null)

/** 统计卡片定义 */
interface StatCard {
  label: string
  value: number
  hint: string
}

/** 内容数据卡片 */
const contentCards = computed<StatCard[]>(() => {
  const data = statistics.value
  return [
    { label: '文章总数', value: data?.articleTotal ?? 0, hint: `已发布 ${data?.articlePublished ?? 0} 篇` },
    { label: '栏目数量', value: data?.categoryTotal ?? 0, hint: '文章分类' },
    { label: '大事记', value: data?.historyEventTotal ?? 0, hint: '时间轴事件' },
    { label: '相册', value: data?.albumTotal ?? 0, hint: `照片 ${data?.photoTotal ?? 0} 张` },
    { label: '轮播图', value: data?.bannerTotal ?? 0, hint: '首页轮播' }
  ]
})

/** 审核待办卡片 */
const auditCards = computed<StatCard[]>(() => {
  const data = statistics.value
  return [
    {
      label: '待审留言',
      value: data?.messagePending ?? 0,
      hint: `留言共 ${data?.messageTotal ?? 0} 条`
    },
    {
      label: '待审投稿',
      value: data?.contributionPending ?? 0,
      hint: `投稿共 ${data?.contributionTotal ?? 0} 条`
    }
  ]
})

/** 待办总数 */
const pendingTotal = computed<number>(
  () => (statistics.value?.messagePending ?? 0) + (statistics.value?.contributionPending ?? 0)
)

/** 加载统计数据 */
async function loadStatistics(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    statistics.value = await getStatisticsApi()
  } catch {
    errorMessage.value = '统计数据加载失败，请确认后端服务已启动'
  } finally {
    loading.value = false
  }
}

/** 跳转审核中心 */
function goAudit(): void {
  void router.push('/admin/audit/message')
}

onMounted(() => {
  void loadStatistics()
})
</script>

<template>
  <section class="dashboard">
    <header class="dashboard__header">
      <div>
        <h2 class="dashboard__title">数据概览</h2>
        <p class="dashboard__desc">
          你好，{{ userStore.displayName }}。当前角色：{{ userStore.roles.join('、') || '无' }}
        </p>
      </div>
      <el-button :loading="loading" @click="loadStatistics">刷新数据</el-button>
    </header>

    <el-skeleton v-if="loading && !statistics" :rows="6" animated />

    <el-result
      v-else-if="errorMessage"
      icon="error"
      title="加载失败"
      :sub-title="errorMessage"
    >
      <template #extra>
        <el-button type="primary" @click="loadStatistics">重新加载</el-button>
      </template>
    </el-result>

    <template v-else>
      <div class="dashboard__section">
        <h3 class="dashboard__section-title">内容数据</h3>
        <div class="dashboard__grid">
          <article v-for="card in contentCards" :key="card.label" class="dashboard__card">
            <p class="dashboard__card-label">{{ card.label }}</p>
            <p class="dashboard__card-value">{{ card.value }}</p>
            <p class="dashboard__card-hint">{{ card.hint }}</p>
          </article>
        </div>
      </div>

      <div class="dashboard__section">
        <h3 class="dashboard__section-title">审核待办</h3>
        <div class="dashboard__grid dashboard__grid--audit">
          <article v-for="card in auditCards" :key="card.label" class="dashboard__card">
            <p class="dashboard__card-label">{{ card.label }}</p>
            <p class="dashboard__card-value dashboard__card-value--warn">{{ card.value }}</p>
            <p class="dashboard__card-hint">{{ card.hint }}</p>
          </article>
          <article class="dashboard__card">
            <p class="dashboard__card-label">用户总数</p>
            <p class="dashboard__card-value">{{ statistics?.userTotal ?? 0 }}</p>
            <p class="dashboard__card-hint">含管理员与普通用户</p>
          </article>
        </div>
        <div class="dashboard__actions">
          <el-button type="primary" :disabled="pendingTotal === 0" @click="goAudit">
            处理审核待办（{{ pendingTotal }}）
          </el-button>
          <el-button @click="router.push('/admin/content/article')">管理文章</el-button>
        </div>
      </div>
    </template>
  </section>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 24px;
  background: #fff;
  border-radius: 10px;
}

.dashboard__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.dashboard__title {
  margin: 0 0 6px;
  font-size: 18px;
}

.dashboard__desc {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.dashboard__section-title {
  margin: 0 0 12px;
  color: var(--color-text-secondary);
  font-size: 14px;
  font-weight: 600;
}

.dashboard__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 12px;
}

.dashboard__grid--audit {
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
}

.dashboard__card {
  padding: 16px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #faf8f5;
}

.dashboard__card-label {
  margin: 0 0 8px;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.dashboard__card-value {
  margin: 0;
  color: var(--color-primary);
  font-size: 26px;
  font-weight: 600;
  line-height: 1.2;
}

.dashboard__card-value--warn {
  color: #b8860b;
}

.dashboard__card-hint {
  margin: 6px 0 0;
  color: #9a9a9a;
  font-size: 12px;
}

.dashboard__actions {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}
</style>
