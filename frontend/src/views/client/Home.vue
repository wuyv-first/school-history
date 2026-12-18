<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getAlbumPageApi } from '@/api/public/album'
import { getArticlePageApi } from '@/api/public/article'
import { getBannerPageApi } from '@/api/public/banner'
import { getPublicConfigApi } from '@/api/public/config'
import { getHistoryEventsApi } from '@/api/public/history'
import type { PublicConfig } from '@/types/client'
import type { AlbumItem, ArticleItem, BannerItem } from '@/types/content'
import type { HistoryEventItem } from '@/types/history'
import { formatDateTime } from '@/utils/format'

/**
 * 前台首页。
 *
 * <p>聚合四类公开数据：轮播图（展示站点风采）、最新文章、校史大事记、影像相册。
 * 数据全部来自 /api/public/** 接口，未登录即可浏览；任一下拉失败统一展示重试入口。</p>
 */
const router = useRouter()

const loading = ref<boolean>(true)
const loadError = ref<boolean>(false)

const banners = ref<BannerItem[]>([])
const articles = ref<ArticleItem[]>([])
const events = ref<HistoryEventItem[]>([])
const albums = ref<AlbumItem[]>([])
const config = ref<PublicConfig>({})

const articleTotal = ref<number>(0)
const eventTotal = ref<number>(0)
const albumTotal = ref<number>(0)

/** 站点名称，配置缺失时回退默认值 */
const siteName = computed<string>(() => config.value.siteName || '校史馆')

/** 站点简介，配置缺失时回退默认文案 */
const siteIntro = computed<string>(
  () => config.value.siteIntro || '记录学校发展历程，珍藏一代代人的校园记忆。'
)

/**
 * 加载首页全部数据。
 *
 * <p>四类数据并行请求，缩短首屏等待；任一请求失败即进入整页重试态。</p>
 */
async function loadHome(): Promise<void> {
  loading.value = true
  loadError.value = false
  try {
    const [bannerResult, articleResult, eventResult, albumResult, siteConfig] = await Promise.all([
      getBannerPageApi({ pageNum: 1, pageSize: 5 }),
      getArticlePageApi({ pageNum: 1, pageSize: 6 }),
      getHistoryEventsApi({ pageNum: 1, pageSize: 6 }),
      getAlbumPageApi({ pageNum: 1, pageSize: 3 }),
      getPublicConfigApi()
    ])
    banners.value = bannerResult.records
    articles.value = articleResult.records
    articleTotal.value = articleResult.total
    events.value = eventResult.records
    eventTotal.value = eventResult.total
    albums.value = albumResult.records
    albumTotal.value = albumResult.total
    config.value = siteConfig
  } catch {
    loadError.value = true
  } finally {
    loading.value = false
  }
}

/**
 * 轮播图点击跳转：站内路由用 router.push，外链新窗口打开。
 *
 * @param banner 轮播图
 */
function handleBannerClick(banner: BannerItem): void {
  const link = banner.linkUrl
  if (!link) {
    return
  }
  if (link.startsWith('http://') || link.startsWith('https://')) {
    window.open(link, '_blank', 'noopener')
    return
  }
  if (link.startsWith('/')) {
    void router.push(link)
  }
}

/** 跳转文章详情 */
function goArticle(id: string): void {
  void router.push({ name: 'ArticleDetail', params: { id } })
}

/** 年份月份文案，如 1958 年 9 月 */
function eventTime(event: HistoryEventItem): string {
  return `${event.year} 年${event.month ? ` ${event.month} 月` : ''}`
}

onMounted(() => {
  void loadHome()
})
</script>

<template>
  <div class="home">
    <el-skeleton v-if="loading" :rows="12" animated />

    <el-result
      v-else-if="loadError"
      icon="error"
      title="首页数据加载失败"
      sub-title="请确认后端服务已启动后重试"
    >
      <template #extra>
        <el-button type="primary" @click="loadHome">重新加载</el-button>
      </template>
    </el-result>

    <template v-else>
      <section class="home__banner">
        <el-carousel v-if="banners.length > 0" height="360px" :interval="5000" arrow="hover">
          <el-carousel-item v-for="banner in banners" :key="banner.id">
            <div class="home__slide" @click="handleBannerClick(banner)">
              <el-image :src="banner.imageUrl" fit="cover" class="home__slide-image">
                <template #error>
                  <div class="home__slide-fallback">{{ banner.title }}</div>
                </template>
              </el-image>
              <div class="home__slide-mask">
                <h2 class="home__slide-title">{{ banner.title }}</h2>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>

        <div v-else class="home__hero">
          <p class="home__hero-eyebrow">School History Museum</p>
          <h1 class="home__hero-title">{{ siteName }}</h1>
          <p class="home__hero-desc">{{ siteIntro }}</p>
          <el-button class="home__hero-button" @click="router.push('/history')">走进校史沿革</el-button>
        </div>
      </section>

      <section class="home__intro">
        <div class="home__intro-text">
          <h2 class="home__intro-title">{{ siteName }}</h2>
          <p class="home__intro-desc">{{ siteIntro }}</p>
        </div>
        <div class="home__stats">
          <div class="home__stat">
            <span class="home__stat-value">{{ articleTotal }}</span>
            <span class="home__stat-label">篇校史文章</span>
          </div>
          <div class="home__stat">
            <span class="home__stat-value">{{ eventTotal }}</span>
            <span class="home__stat-label">个大事记节点</span>
          </div>
          <div class="home__stat">
            <span class="home__stat-value">{{ albumTotal }}</span>
            <span class="home__stat-label">个影像相册</span>
          </div>
        </div>
      </section>

      <section class="home__section">
        <header class="home__section-head">
          <h2 class="home__section-title">最新文章</h2>
          <router-link class="home__more" to="/articles">查看全部 →</router-link>
        </header>

        <el-empty v-if="articles.length === 0" description="暂无已发布文章" />
        <div v-else class="home__articles">
          <article
            v-for="article in articles"
            :key="article.id"
            class="home__article"
            @click="goArticle(article.id)"
          >
            <el-image :src="article.coverUrl || ''" fit="cover" class="home__article-cover">
              <template #error>
                <div class="home__cover-fallback">校史</div>
              </template>
            </el-image>
            <div class="home__article-body">
              <div class="home__article-tags">
                <el-tag v-if="article.categoryName" size="small" type="danger" effect="plain">
                  {{ article.categoryName }}
                </el-tag>
              </div>
              <h3 class="home__article-title">{{ article.title }}</h3>
              <p class="home__article-summary">{{ article.summary || '暂无摘要' }}</p>
              <p class="home__article-meta">
                {{ article.author || '校史馆' }} · {{ formatDateTime(article.publishTime || article.createTime) }}
              </p>
            </div>
          </article>
        </div>
      </section>

      <div class="home__columns">
        <section class="home__panel">
          <header class="home__section-head">
            <h2 class="home__section-title">校史大事记</h2>
            <router-link class="home__more" to="/history">完整时间轴 →</router-link>
          </header>

          <el-empty v-if="events.length === 0" description="暂无大事记" />
          <ul v-else class="home__events">
            <li v-for="event in events" :key="event.id" class="home__event">
              <span class="home__event-time">{{ eventTime(event) }}</span>
              <div class="home__event-body">
                <h3 class="home__event-title">{{ event.title }}</h3>
                <p class="home__event-desc">{{ event.description || '暂无详细描述' }}</p>
              </div>
            </li>
          </ul>
        </section>

        <section class="home__panel">
          <header class="home__section-head">
            <h2 class="home__section-title">校园影像</h2>
            <router-link class="home__more" to="/albums">全部相册 →</router-link>
          </header>

          <el-empty v-if="albums.length === 0" description="暂无相册" />
          <div v-else class="home__albums">
            <router-link
              v-for="album in albums"
              :key="album.id"
              class="home__album"
              :to="`/albums/${album.id}`"
            >
              <el-image :src="album.coverUrl || ''" fit="cover" class="home__album-cover">
                <template #error>
                  <div class="home__cover-fallback">影像</div>
                </template>
              </el-image>
              <span class="home__album-name">{{ album.name }}</span>
              <span class="home__album-count">{{ album.photoCount ?? 0 }} 张照片</span>
            </router-link>
          </div>
        </section>
      </div>

      <section class="home__cta">
        <div>
          <h2 class="home__cta-title">你也有校史故事想讲？</h2>
          <p class="home__cta-desc">欢迎投稿老照片与校园记忆，审核通过后将展示在校史馆首页。</p>
        </div>
        <div class="home__cta-actions">
          <el-button type="primary" @click="router.push('/contributions')">我要投稿</el-button>
          <el-button @click="router.push('/messages')">校友留言</el-button>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 24px;
  max-width: 1200px;
  margin: 0 auto;
}

.home__banner {
  overflow: hidden;
  border-radius: 14px;
  background: #2b1a17;
}

.home__slide {
  position: relative;
  height: 360px;
  cursor: pointer;
}

.home__slide-image {
  width: 100%;
  height: 360px;
}

.home__slide-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 360px;
  color: rgba(255, 255, 255, 0.9);
  font-size: 30px;
  letter-spacing: 4px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
}

.home__slide-mask {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 40px 32px 24px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.65) 100%);
}

.home__slide-title {
  margin: 0;
  color: #fff;
  font-size: 24px;
  letter-spacing: 2px;
}

.home__hero {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  height: 360px;
  padding: 0 32px;
  text-align: center;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
}

.home__hero-eyebrow {
  margin: 0;
  color: rgba(255, 255, 255, 0.65);
  font-size: 13px;
  letter-spacing: 6px;
  text-transform: uppercase;
}

.home__hero-title {
  margin: 0;
  color: #fff;
  font-size: 40px;
  letter-spacing: 8px;
}

.home__hero-desc {
  max-width: 620px;
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 15px;
  line-height: 1.9;
}

.home__hero-button {
  margin-top: 8px;
  background: transparent;
  border-color: rgba(255, 255, 255, 0.7);
  color: #fff;
}

.home__intro {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 32px;
  padding: 28px 32px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 14px;
}

.home__intro-title {
  margin: 0 0 8px;
  font-size: 22px;
  letter-spacing: 2px;
}

.home__intro-desc {
  max-width: 620px;
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 14px;
  line-height: 1.9;
}

.home__stats {
  display: flex;
  gap: 28px;
  flex: 0 0 auto;
}

.home__stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.home__stat-value {
  color: #8c1c13;
  font-size: 26px;
  font-weight: 700;
}

.home__stat-label {
  color: var(--color-text-secondary);
  font-size: 12px;
}

.home__section,
.home__panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 24px 28px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 14px;
}

.home__section-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}

.home__section-title {
  position: relative;
  margin: 0;
  padding-left: 12px;
  font-size: 18px;
  letter-spacing: 1px;
}

.home__section-title::before {
  position: absolute;
  top: 4px;
  bottom: 4px;
  left: 0;
  width: 4px;
  border-radius: 2px;
  background: #8c1c13;
  content: '';
}

.home__more {
  color: #8c1c13;
  font-size: 13px;
  text-decoration: none;
}

.home__articles {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.home__article {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid var(--color-border);
  border-radius: 12px;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.home__article:hover {
  box-shadow: 0 10px 24px rgba(43, 26, 23, 0.12);
  transform: translateY(-2px);
}

.home__article-cover {
  width: 100%;
  height: 150px;
}

.home__cover-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  min-height: 100px;
  color: #c6b9a8;
  font-size: 15px;
  letter-spacing: 3px;
  background: linear-gradient(135deg, #f3efe8 0%, #e6ddd0 100%);
}

.home__article-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 8px;
  padding: 14px 16px 16px;
}

.home__article-tags {
  display: flex;
  gap: 6px;
  min-height: 22px;
}

.home__article-title {
  margin: 0;
  font-size: 15px;
  line-height: 1.6;
}

.home__article-summary {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.home__article-meta {
  margin: auto 0 0;
  color: #a5a5a5;
  font-size: 12px;
}

.home__columns {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.home__events {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.home__event {
  display: flex;
  gap: 14px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--color-border);
}

.home__event:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.home__event-time {
  flex: 0 0 88px;
  color: #8c1c13;
  font-size: 13px;
  font-weight: 600;
}

.home__event-body {
  min-width: 0;
}

.home__event-title {
  margin: 0 0 4px;
  font-size: 15px;
}

.home__event-desc {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.home__albums {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.home__album {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr);
  grid-template-rows: auto auto;
  gap: 2px 12px;
  color: inherit;
  text-decoration: none;
}

.home__album-cover {
  grid-row: span 2;
  width: 96px;
  height: 68px;
  border-radius: 8px;
}

.home__album-name {
  font-size: 14px;
  font-weight: 600;
}

.home__album-count {
  color: var(--color-text-secondary);
  font-size: 12px;
}

.home__cta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 26px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
}

.home__cta-title {
  margin: 0 0 6px;
  color: #fff;
  font-size: 20px;
  letter-spacing: 1px;
}

.home__cta-desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: 13px;
}

.home__cta-actions {
  display: flex;
  gap: 12px;
  flex: 0 0 auto;
}

@media (max-width: 1024px) {
  .home__articles {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .home__columns {
    grid-template-columns: minmax(0, 1fr);
  }

  .home__intro {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 720px) {
  .home__articles {
    grid-template-columns: minmax(0, 1fr);
  }

  .home__cta {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
