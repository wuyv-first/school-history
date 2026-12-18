<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getAlbumPageApi } from '@/api/public/album'
import type { AlbumItem } from '@/types/content'

/**
 * 影像图库列表页。
 *
 * <p>按相册维度浏览校史影像，展示封面、照片数量与简介；点击进入相册查看全部照片。</p>
 */
const albums = ref<AlbumItem[]>([])
const keyword = ref<string>('')
const pageNum = ref<number>(1)
const pageSize = ref<number>(9)
const total = ref<number>(0)

const loading = ref<boolean>(false)
const errorMessage = ref<string>('')

/** 加载相册列表 */
async function loadAlbums(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getAlbumPageApi({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: keyword.value.trim() || undefined
    })
    albums.value = result.records
    total.value = result.total
  } catch {
    albums.value = []
    total.value = 0
    errorMessage.value = '相册加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

/** 搜索：回到第一页 */
function handleSearch(): void {
  pageNum.value = 1
  void loadAlbums()
}

/** 重置关键词 */
function handleReset(): void {
  keyword.value = ''
  handleSearch()
}

/**
 * 翻页。
 *
 * @param page 目标页码
 */
function handlePageChange(page: number): void {
  pageNum.value = page
  void loadAlbums()
}

onMounted(() => {
  void loadAlbums()
})
</script>

<template>
  <section class="albums">
    <header class="albums__hero">
      <h1 class="albums__title">影像图库</h1>
      <p class="albums__desc">老照片是校史最直观的注脚，按相册翻阅不同年代的校园光影。</p>
    </header>

    <div class="albums__filter">
      <el-input
        v-model="keyword"
        class="albums__keyword"
        placeholder="搜索相册名称或简介"
        clearable
        @keyup.enter="handleSearch"
        @clear="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="handleReset">重置</el-button>
    </div>

    <div v-loading="loading" class="albums__body">
      <el-result v-if="errorMessage" icon="error" title="加载失败" :sub-title="errorMessage">
        <template #extra>
          <el-button type="primary" @click="loadAlbums">重新加载</el-button>
        </template>
      </el-result>

      <el-empty v-else-if="!loading && albums.length === 0" description="暂无相册，敬请期待" />

      <div v-else class="albums__grid">
        <router-link
          v-for="album in albums"
          :key="album.id"
          class="albums__card"
          :to="`/albums/${album.id}`"
        >
          <el-image :src="album.coverUrl || ''" fit="cover" class="albums__cover">
            <template #error>
              <div class="albums__cover-fallback">影像</div>
            </template>
          </el-image>
          <div class="albums__body-info">
            <h2 class="albums__name">{{ album.name }}</h2>
            <p class="albums__desc-text">{{ album.description || '暂无相册简介' }}</p>
            <span class="albums__count">{{ album.photoCount ?? 0 }} 张照片</span>
          </div>
        </router-link>
      </div>
    </div>

    <footer v-if="total > 0" class="albums__pager">
      <el-pagination
        :current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        background
        @current-change="handlePageChange"
      />
    </footer>
  </section>
</template>

<style scoped>
.albums {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1100px;
  margin: 0 auto;
}

.albums__hero {
  padding: 28px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.albums__title {
  margin: 0 0 10px;
  font-size: 28px;
  letter-spacing: 3px;
}

.albums__desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
}

.albums__filter {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  padding: 16px 20px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 12px;
}

.albums__keyword {
  width: 300px;
}

.albums__body {
  min-height: 220px;
}

.albums__grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.albums__card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: inherit;
  text-decoration: none;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 12px;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.albums__card:hover {
  box-shadow: 0 10px 24px rgba(43, 26, 23, 0.12);
  transform: translateY(-2px);
}

.albums__cover {
  width: 100%;
  height: 180px;
}

.albums__cover-fallback {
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

.albums__body-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 16px 16px;
}

.albums__name {
  margin: 0;
  font-size: 16px;
}

.albums__desc-text {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.albums__count {
  color: #8c1c13;
  font-size: 12px;
}

.albums__pager {
  display: flex;
  justify-content: center;
  padding: 8px 0 16px;
}

@media (max-width: 900px) {
  .albums__grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .albums__grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .albums__keyword {
    width: 100%;
  }
}
</style>
