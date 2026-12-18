<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getArticlePageApi } from '@/api/public/article'
import { getPublicCategoryListApi } from '@/api/public/category'
import type { ArticleItem, CategoryItem } from '@/types/content'
import { formatDateTime } from '@/utils/format'

/**
 * 文章资讯列表页。
 *
 * <p>支持关键词（标题 / 摘要）与栏目筛选、分页浏览；只展示已发布文章。
 * 筛选条件变化时回到第一页，避免出现空页。</p>
 */
const router = useRouter()

const categories = ref<CategoryItem[]>([])
const articles = ref<ArticleItem[]>([])

const keyword = ref<string>('')
const categoryId = ref<string>('')
const pageNum = ref<number>(1)
const pageSize = ref<number>(10)
const total = ref<number>(0)

const loading = ref<boolean>(false)
const errorMessage = ref<string>('')

/** 加载栏目下拉（失败不阻塞列表） */
async function loadCategories(): Promise<void> {
  try {
    categories.value = await getPublicCategoryListApi()
  } catch {
    categories.value = []
  }
}

/** 加载文章列表 */
async function loadArticles(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getArticlePageApi({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: keyword.value.trim() || undefined,
      categoryId: categoryId.value || undefined
    })
    articles.value = result.records
    total.value = result.total
  } catch {
    errorMessage.value = '文章列表加载失败，请稍后重试'
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/** 查询：重置到第一页 */
function handleSearch(): void {
  pageNum.value = 1
  void loadArticles()
}

/** 重置筛选条件 */
function handleReset(): void {
  keyword.value = ''
  categoryId.value = ''
  handleSearch()
}

/**
 * 翻页。
 *
 * @param page 目标页码
 */
function handlePageChange(page: number): void {
  pageNum.value = page
  void loadArticles()
}

/** 跳转文章详情 */
function goDetail(id: string): void {
  void router.push({ name: 'ArticleDetail', params: { id } })
}

onMounted(() => {
  void loadCategories()
  void loadArticles()
})
</script>

<template>
  <section class="articles">
    <header class="articles__hero">
      <h1 class="articles__title">文章资讯</h1>
      <p class="articles__desc">校史沿革、校园记忆与校友风采，都在这里被记录与传承。</p>
    </header>

    <div class="articles__filter">
      <el-input
        v-model="keyword"
        class="articles__keyword"
        placeholder="搜索文章标题或摘要"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-select v-model="categoryId" class="articles__select" placeholder="全部栏目" clearable>
        <el-option
          v-for="category in categories"
          :key="category.id"
          :label="category.name"
          :value="category.id"
        />
      </el-select>
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <div v-loading="loading" class="articles__body">
      <el-result
        v-if="errorMessage"
        icon="error"
        title="加载失败"
        :sub-title="errorMessage"
      >
        <template #extra>
          <el-button type="primary" @click="loadArticles">重新加载</el-button>
        </template>
      </el-result>

      <el-empty v-else-if="!loading && articles.length === 0" description="没有匹配的文章，换个关键词试试" />

      <ul v-else class="articles__list">
        <li
          v-for="article in articles"
          :key="article.id"
          class="articles__item"
          @click="goDetail(article.id)"
        >
          <el-image :src="article.coverUrl || ''" fit="cover" class="articles__cover">
            <template #error>
              <div class="articles__cover-fallback">校史</div>
            </template>
          </el-image>

          <div class="articles__content">
            <div class="articles__meta-row">
              <el-tag v-if="article.categoryName" size="small" type="danger" effect="plain">
                {{ article.categoryName }}
              </el-tag>
              <el-tag v-if="article.isTop === 1" size="small" type="warning" effect="plain">置顶</el-tag>
              <span class="articles__time">
                {{ formatDateTime(article.publishTime || article.createTime) }}
              </span>
            </div>
            <h2 class="articles__item-title">{{ article.title }}</h2>
            <p class="articles__summary">{{ article.summary || '暂无摘要' }}</p>
            <p class="articles__info">
              {{ article.author || '校史馆' }} · 阅读 {{ article.viewCount }}
            </p>
          </div>
        </li>
      </ul>
    </div>

    <footer v-if="total > 0" class="articles__pager">
      <el-pagination
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next, jumper"
        background
        @current-change="handlePageChange"
      />
    </footer>
  </section>
</template>

<style scoped>
.articles {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1000px;
  margin: 0 auto;
}

.articles__hero {
  padding: 28px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.articles__title {
  margin: 0 0 10px;
  font-size: 28px;
  letter-spacing: 3px;
}

.articles__desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
}

.articles__filter {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding: 16px 20px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 12px;
}

.articles__keyword {
  width: 280px;
}

.articles__select {
  width: 180px;
}

.articles__body {
  min-height: 220px;
}

.articles__list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.articles__item {
  display: flex;
  gap: 18px;
  padding: 16px;
  cursor: pointer;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 12px;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.articles__item:hover {
  box-shadow: 0 10px 24px rgba(43, 26, 23, 0.1);
  transform: translateY(-2px);
}

.articles__cover {
  flex: 0 0 200px;
  width: 200px;
  height: 130px;
  border-radius: 8px;
}

.articles__cover-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #c6b9a8;
  font-size: 16px;
  letter-spacing: 3px;
  background: linear-gradient(135deg, #f3efe8 0%, #e6ddd0 100%);
}

.articles__content {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.articles__meta-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.articles__time {
  margin-left: auto;
  color: #a5a5a5;
  font-size: 12px;
}

.articles__item-title {
  margin: 0;
  font-size: 17px;
  line-height: 1.5;
}

.articles__summary {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.8;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.articles__info {
  margin: auto 0 0;
  color: #a5a5a5;
  font-size: 12px;
}

.articles__pager {
  display: flex;
  justify-content: center;
  padding: 8px 0 16px;
}

@media (max-width: 720px) {
  .articles__cover {
    flex: 0 0 120px;
    width: 120px;
    height: 100px;
  }

  .articles__keyword,
  .articles__select {
    width: 100%;
  }
}
</style>
