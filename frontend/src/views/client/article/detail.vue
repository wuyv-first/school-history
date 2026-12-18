<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getArticleDetailApi } from '@/api/public/article'
import { addCollectionApi, checkCollectionApi } from '@/api/user/collection'
import { useUserStore } from '@/stores/user'
import type { ArticleDetail } from '@/types/content'
import { formatDateTime } from '@/utils/format'

/**
 * 文章详情页。
 *
 * <p>展示正文、作者与浏览量；登录用户可收藏，未登录点击收藏会跳转登录页并携带回跳地址。
 * 文章不存在或已下架时展示错误兜底，不出现白屏。</p>
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const article = ref<ArticleDetail | null>(null)
const loading = ref<boolean>(true)
const errorMessage = ref<string>('')

const collected = ref<boolean>(false)
const collecting = ref<boolean>(false)

/** 路由参数中的文章ID */
const articleId = computed<string>(() => String(route.params.id ?? ''))

/** 正文按空行拆分为段落，保留排版 */
const paragraphs = computed<string[]>(() => {
  const content = article.value?.content
  if (!content) {
    return []
  }
  return content
    .split(/\n+/)
    .map((line) => line.trim())
    .filter((line) => line.length > 0)
})

/** 加载文章详情 */
async function loadArticle(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  if (!articleId.value) {
    errorMessage.value = '文章不存在或已被删除'
    loading.value = false
    return
  }
  try {
    article.value = await getArticleDetailApi(articleId.value)
    void loadCollected()
  } catch {
    article.value = null
    errorMessage.value = '文章不存在或已被删除'
  } finally {
    loading.value = false
  }
}

/** 回显收藏状态（未登录不请求） */
async function loadCollected(): Promise<void> {
  if (!userStore.isLoggedIn) {
    return
  }
  try {
    collected.value = await checkCollectionApi({
      targetType: 'ARTICLE',
      targetId: articleId.value
    })
  } catch {
    collected.value = false
  }
}

/** 收藏文章：未登录先跳登录页 */
async function handleCollect(): Promise<void> {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('登录后才能收藏文章')
    await router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }
  if (collected.value || collecting.value) {
    return
  }
  collecting.value = true
  try {
    await addCollectionApi({ targetType: 'ARTICLE', targetId: articleId.value })
    collected.value = true
    ElMessage.success('收藏成功，可在个人中心查看')
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    collecting.value = false
  }
}

/** 返回列表 */
function goBack(): void {
  void router.push({ name: 'ArticleList' })
}

onMounted(() => {
  void loadArticle()
})
</script>

<template>
  <section class="detail">
    <el-breadcrumb class="detail__crumb" separator="/">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/articles' }">文章资讯</el-breadcrumb-item>
      <el-breadcrumb-item>正文</el-breadcrumb-item>
    </el-breadcrumb>

    <el-skeleton v-if="loading" :rows="10" animated />

    <el-result
      v-else-if="errorMessage"
      icon="warning"
      title="无法查看该文章"
      :sub-title="errorMessage"
    >
      <template #extra>
        <el-button type="primary" @click="goBack">返回文章列表</el-button>
      </template>
    </el-result>

    <article v-else-if="article" class="detail__card">
      <header class="detail__header">
        <div class="detail__tags">
          <el-tag v-if="article.categoryName" size="small" type="danger" effect="plain">
            {{ article.categoryName }}
          </el-tag>
          <el-tag v-if="article.isTop === 1" size="small" type="warning" effect="plain">置顶</el-tag>
        </div>
        <h1 class="detail__title">{{ article.title }}</h1>
        <p class="detail__meta">
          <span>{{ article.author || '校史馆' }}</span>
          <span>发布于 {{ formatDateTime(article.publishTime || article.createTime) }}</span>
          <span>阅读 {{ article.viewCount }}</span>
        </p>
      </header>

      <el-image v-if="article.coverUrl" :src="article.coverUrl" fit="cover" class="detail__cover">
        <template #error>
          <div class="detail__cover-fallback">封面暂不可用</div>
        </template>
      </el-image>

      <p v-if="article.summary" class="detail__summary">{{ article.summary }}</p>

      <div class="detail__content">
        <p v-for="(paragraph, index) in paragraphs" :key="index" class="detail__paragraph">
          {{ paragraph }}
        </p>
        <el-empty v-if="paragraphs.length === 0" description="暂无正文内容" />
      </div>

      <footer class="detail__footer">
        <el-button
          type="primary"
          :plain="collected"
          :loading="collecting"
          :disabled="collected"
          @click="handleCollect"
        >
          {{ collected ? '已收藏' : '收藏文章' }}
        </el-button>
        <el-button @click="goBack">返回列表</el-button>
      </footer>
    </article>
  </section>
</template>

<style scoped>
.detail {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 900px;
  margin: 0 auto;
}

.detail__crumb {
  padding: 0 4px;
}

.detail__card {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 32px 40px 28px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 14px;
}

.detail__header {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail__tags {
  display: flex;
  gap: 8px;
}

.detail__title {
  margin: 0;
  font-size: 28px;
  line-height: 1.45;
  letter-spacing: 1px;
}

.detail__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin: 0;
  color: #a5a5a5;
  font-size: 13px;
}

.detail__cover {
  width: 100%;
  max-height: 380px;
  border-radius: 10px;
}

.detail__cover-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 200px;
  color: #c6b9a8;
  font-size: 14px;
  letter-spacing: 3px;
  background: linear-gradient(135deg, #f3efe8 0%, #e6ddd0 100%);
}

.detail__summary {
  margin: 0;
  padding: 14px 18px;
  background: #faf7f2;
  border-left: 3px solid #8c1c13;
  border-radius: 4px;
  color: var(--color-text-secondary);
  font-size: 14px;
  line-height: 1.9;
}

.detail__content {
  color: #3a3a3a;
  font-size: 15px;
  line-height: 2;
}

.detail__paragraph {
  margin: 0 0 14px;
  text-indent: 2em;
  white-space: pre-wrap;
}

.detail__footer {
  display: flex;
  gap: 12px;
  padding-top: 8px;
  border-top: 1px solid var(--color-border);
}

@media (max-width: 720px) {
  .detail__card {
    padding: 22px 20px;
  }

  .detail__title {
    font-size: 22px;
  }
}
</style>
