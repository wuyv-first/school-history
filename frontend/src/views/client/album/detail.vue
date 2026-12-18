<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAlbumDetailApi } from '@/api/public/album'
import { getPhotoPageApi } from '@/api/public/photo'
import { addCollectionApi } from '@/api/user/collection'
import { useUserStore } from '@/stores/user'
import type { AlbumItem, PhotoItem } from '@/types/content'
import { formatDateTime } from '@/utils/format'

/**
 * 相册详情页。
 *
 * <p>展示相册信息与照片九宫格，点击照片弹出大图查看；登录用户可收藏单张照片。</p>
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const album = ref<AlbumItem | null>(null)
const photos = ref<PhotoItem[]>([])

const pageNum = ref<number>(1)
const pageSize = ref<number>(12)
const total = ref<number>(0)

const loading = ref<boolean>(true)
const errorMessage = ref<string>('')

const dialogVisible = ref<boolean>(false)
const activePhoto = ref<PhotoItem | null>(null)
const collectedIds = ref<string[]>([])
const collecting = ref<boolean>(false)

/** 路由参数中的相册ID */
const albumId = computed<string>(() => String(route.params.id ?? ''))

/** 加载相册信息与首页照片 */
async function loadAlbum(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  if (!albumId.value) {
    errorMessage.value = '相册不存在或已下架'
    loading.value = false
    return
  }
  try {
    const [albumDetail, photoPage] = await Promise.all([
      getAlbumDetailApi(albumId.value),
      getPhotoPageApi({ albumId: albumId.value, pageNum: pageNum.value, pageSize: pageSize.value })
    ])
    album.value = albumDetail
    photos.value = photoPage.records
    total.value = photoPage.total
  } catch {
    album.value = null
    photos.value = []
    total.value = 0
    errorMessage.value = '相册不存在或已下架'
  } finally {
    loading.value = false
  }
}

/** 仅重新加载照片（翻页用） */
async function loadPhotos(): Promise<void> {
  loading.value = true
  try {
    const result = await getPhotoPageApi({
      albumId: albumId.value,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    photos.value = result.records
    total.value = result.total
  } catch {
    photos.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/**
 * 翻页。
 *
 * @param page 目标页码
 */
function handlePageChange(page: number): void {
  pageNum.value = page
  void loadPhotos()
}

/**
 * 打开照片大图。
 *
 * @param photo 被点击的照片
 */
function openPhoto(photo: PhotoItem): void {
  activePhoto.value = photo
  dialogVisible.value = true
}

/** 收藏当前查看的照片 */
async function handleCollectPhoto(): Promise<void> {
  const photo = activePhoto.value
  if (!photo) {
    return
  }
  if (!userStore.isLoggedIn) {
    ElMessage.warning('登录后才能收藏照片')
    dialogVisible.value = false
    await router.push({ name: 'Login', query: { redirect: route.fullPath } })
    return
  }
  if (collectedIds.value.includes(photo.id) || collecting.value) {
    return
  }
  collecting.value = true
  try {
    await addCollectionApi({ targetType: 'PHOTO', targetId: photo.id })
    collectedIds.value = [...collectedIds.value, photo.id]
    ElMessage.success('收藏成功，可在个人中心查看')
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    collecting.value = false
  }
}

/** 返回相册列表 */
function goBack(): void {
  void router.push({ name: 'AlbumList' })
}

onMounted(() => {
  void loadAlbum()
})
</script>

<template>
  <section class="album">
    <el-breadcrumb class="album__crumb" separator="/">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/albums' }">影像图库</el-breadcrumb-item>
      <el-breadcrumb-item>{{ album?.name || '相册详情' }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-skeleton v-if="loading && !album" :rows="8" animated />

    <el-result v-else-if="errorMessage" icon="warning" title="无法查看该相册" :sub-title="errorMessage">
      <template #extra>
        <el-button type="primary" @click="goBack">返回相册列表</el-button>
      </template>
    </el-result>

    <template v-else>
      <header v-if="album" class="album__hero">
        <div class="album__hero-text">
          <h1 class="album__title">{{ album.name }}</h1>
          <p class="album__desc">{{ album.description || '暂无相册简介' }}</p>
          <p class="album__meta">
            共 {{ album.photoCount ?? total }} 张照片 · 更新于 {{ formatDateTime(album.updateTime) }}
          </p>
        </div>
        <el-image v-if="album.coverUrl" :src="album.coverUrl" fit="cover" class="album__hero-cover">
          <template #error>
            <div class="album__cover-fallback">影像</div>
          </template>
        </el-image>
      </header>

      <div v-loading="loading" class="album__body">
        <el-empty v-if="!loading && photos.length === 0" description="相册内暂无照片" />

        <div v-else class="album__grid">
          <figure
            v-for="photo in photos"
            :key="photo.id"
            class="album__item"
            @click="openPhoto(photo)"
          >
            <el-image :src="photo.imageUrl" fit="cover" class="album__photo">
              <template #error>
                <div class="album__photo-fallback">照片暂不可用</div>
              </template>
            </el-image>
            <figcaption class="album__caption">
              <span class="album__caption-title">{{ photo.title || '未命名照片' }}</span>
              <span v-if="photo.shootYear" class="album__caption-year">{{ photo.shootYear }} 年</span>
            </figcaption>
          </figure>
        </div>
      </div>

      <footer v-if="total > pageSize" class="album__pager">
        <el-pagination
          :current-page="pageNum"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          background
          @current-change="handlePageChange"
        />
      </footer>
    </template>

    <el-dialog v-model="dialogVisible" :title="activePhoto?.title || '照片详情'" width="720px">
      <div v-if="activePhoto" class="album__dialog">
        <el-image :src="activePhoto.imageUrl" fit="contain" class="album__dialog-image">
          <template #error>
            <div class="album__photo-fallback">照片暂不可用</div>
          </template>
        </el-image>
        <p class="album__dialog-desc">{{ activePhoto.description || '暂无照片说明' }}</p>
        <p class="album__dialog-meta">
          <span v-if="activePhoto.shootYear">拍摄于 {{ activePhoto.shootYear }} 年</span>
          <span v-if="activePhoto.albumName">所属相册：{{ activePhoto.albumName }}</span>
        </p>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button
          type="primary"
          :loading="collecting"
          :disabled="activePhoto ? collectedIds.includes(activePhoto.id) : false"
          @click="handleCollectPhoto"
        >
          {{ activePhoto && collectedIds.includes(activePhoto.id) ? '已收藏' : '收藏照片' }}
        </el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.album {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 1100px;
  margin: 0 auto;
}

.album__crumb {
  padding: 0 4px;
}

.album__hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 26px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.album__title {
  margin: 0 0 10px;
  font-size: 26px;
  letter-spacing: 2px;
}

.album__desc {
  max-width: 620px;
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
  line-height: 1.8;
}

.album__meta {
  margin: 10px 0 0;
  color: rgba(255, 255, 255, 0.65);
  font-size: 12px;
}

.album__hero-cover {
  flex: 0 0 160px;
  width: 160px;
  height: 110px;
  border-radius: 10px;
}

.album__cover-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #c6b9a8;
  font-size: 14px;
  letter-spacing: 3px;
  background: #f3efe8;
}

.album__body {
  min-height: 200px;
}

.album__grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.album__item {
  overflow: hidden;
  margin: 0;
  cursor: pointer;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 12px;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}

.album__item:hover {
  box-shadow: 0 10px 24px rgba(43, 26, 23, 0.12);
  transform: translateY(-2px);
}

.album__photo {
  width: 100%;
  height: 170px;
}

.album__photo-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  min-height: 110px;
  color: #c6b9a8;
  font-size: 13px;
  background: linear-gradient(135deg, #f3efe8 0%, #e6ddd0 100%);
}

.album__caption {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 14px;
}

.album__caption-title {
  overflow: hidden;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.album__caption-year {
  flex: 0 0 auto;
  color: #8c1c13;
  font-size: 12px;
}

.album__pager {
  display: flex;
  justify-content: center;
  padding: 8px 0 16px;
}

.album__dialog {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.album__dialog-image {
  width: 100%;
  max-height: 420px;
  border-radius: 8px;
}

.album__dialog-desc {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 14px;
  line-height: 1.8;
}

.album__dialog-meta {
  display: flex;
  gap: 18px;
  margin: 0;
  color: #a5a5a5;
  font-size: 12px;
}

@media (max-width: 900px) {
  .album__grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .album__hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .album__hero-cover {
    width: 100%;
    height: 180px;
  }
}
</style>
