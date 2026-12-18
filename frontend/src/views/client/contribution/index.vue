<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'
import { getPublicContributionPageApi } from '@/api/public/contribution'
import { submitContributionApi } from '@/api/user/contribution'
import { uploadUserImageApi } from '@/api/user'
import { useUserStore } from '@/stores/user'
import type { ContributionItem } from '@/types/audit'
import type { ContributionSubmitPayload } from '@/types/client'
import { formatDateTime } from '@/utils/format'

/**
 * 校史投稿页。
 *
 * <p>左侧展示审核通过的公开投稿，右侧为投稿表单：登录后可提交标题、正文、
 * 联系方式与配图，提交后进入待审核状态，可在「个人中心 · 我的投稿」跟踪进度。</p>
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const contributions = ref<ContributionItem[]>([])
const pageNum = ref<number>(1)
const pageSize = ref<number>(6)
const total = ref<number>(0)
const loading = ref<boolean>(false)
const errorMessage = ref<string>('')

const formRef = ref<FormInstance>()
const submitting = ref<boolean>(false)
const uploading = ref<boolean>(false)
const form = reactive<Required<ContributionSubmitPayload>>({
  title: '',
  content: '',
  contact: '',
  attachUrl: ''
})

/** 投稿校验规则 */
const rules: FormRules<Required<ContributionSubmitPayload>> = {
  title: [
    { required: true, message: '请输入投稿标题', trigger: 'blur' },
    { max: 150, message: '标题长度不能超过 150 字', trigger: 'blur' }
  ],
  content: [
    { required: true, message: '请输入投稿正文', trigger: 'blur' },
    { min: 10, max: 20000, message: '正文长度为 10-20000 字', trigger: 'blur' }
  ],
  contact: [{ max: 100, message: '联系方式长度不能超过 100 字', trigger: 'blur' }]
}

/** 加载公开发布的投稿 */
async function loadContributions(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getPublicContributionPageApi({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    contributions.value = result.records
    total.value = result.total
  } catch {
    contributions.value = []
    total.value = 0
    errorMessage.value = '投稿加载失败，请稍后重试'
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
  void loadContributions()
}

/** 未登录时跳转登录页并携带回跳地址 */
async function goLogin(): Promise<void> {
  await router.push({ name: 'Login', query: { redirect: route.fullPath } })
}

/**
 * 上传配图前校验：仅图片且不超过 5MB。
 *
 * @param file 待上传文件
 * @returns 是否允许上传
 */
function beforeUpload(file: UploadRawFile): boolean {
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return false
  }
  return true
}

/**
 * 上传投稿配图。
 *
 * @param options el-upload 上传参数
 */
async function handleUpload(options: UploadRequestOptions): Promise<void> {
  uploading.value = true
  try {
    const result = await uploadUserImageApi(options.file)
    form.attachUrl = result.url
    ElMessage.success('配图上传成功')
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    uploading.value = false
  }
}

/** 提交投稿 */
async function handleSubmit(): Promise<void> {
  if (!formRef.value || submitting.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    await submitContributionApi({
      title: form.title.trim(),
      content: form.content.trim(),
      contact: form.contact.trim() || undefined,
      attachUrl: form.attachUrl || undefined
    })
    ElMessage.success('投稿已提交，审核通过后将公开展示')
    form.title = ''
    form.content = ''
    form.contact = ''
    form.attachUrl = ''
    formRef.value.resetFields()
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadContributions()
})
</script>

<template>
  <section class="contribution">
    <header class="contribution__hero">
      <h1 class="contribution__title">校史投稿</h1>
      <p class="contribution__desc">把你的校史记忆、老照片线索交给校史馆，经审核后将与更多校友分享。</p>
    </header>

    <div class="contribution__layout">
      <div class="contribution__list-panel">
        <header class="contribution__panel-head">
          <h2 class="contribution__panel-title">校友投稿精选</h2>
          <span class="contribution__panel-count">共 {{ total }} 篇</span>
        </header>

        <div v-loading="loading" class="contribution__list-body">
          <el-result v-if="errorMessage" icon="error" title="加载失败" :sub-title="errorMessage">
            <template #extra>
              <el-button type="primary" @click="loadContributions">重新加载</el-button>
            </template>
          </el-result>

          <el-empty
            v-else-if="!loading && contributions.length === 0"
            description="暂无公开投稿，欢迎成为第一位投稿人"
          />

          <ul v-else class="contribution__list">
            <li v-for="item in contributions" :key="item.id" class="contribution__item">
              <h3 class="contribution__item-title">{{ item.title }}</h3>
              <p class="contribution__item-content">{{ item.content }}</p>
              <el-image
                v-if="item.attachUrl"
                :src="item.attachUrl"
                fit="cover"
                class="contribution__item-image"
              >
                <template #error>
                  <div class="contribution__image-fallback">配图暂不可用</div>
                </template>
              </el-image>
              <p class="contribution__item-meta">
                <span>{{ item.nickname || '匿名校友' }}</span>
                <span>{{ formatDateTime(item.createTime) }}</span>
              </p>
            </li>
          </ul>
        </div>

        <footer v-if="total > pageSize" class="contribution__pager">
          <el-pagination
            :current-page="pageNum"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            background
            @current-change="handlePageChange"
          />
        </footer>
      </div>

      <aside class="contribution__form-panel">
        <h2 class="contribution__panel-title">我要投稿</h2>

        <template v-if="userStore.isLoggedIn">
          <p class="contribution__form-tip">
            当前登录：{{ userStore.displayName }}，投稿通过审核后将公开展示。
          </p>
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
            <el-form-item label="投稿标题" prop="title">
              <el-input v-model="form.title" maxlength="150" show-word-limit placeholder="一句话概括你的校史故事" />
            </el-form-item>
            <el-form-item label="投稿正文" prop="content">
              <el-input
                v-model="form.content"
                type="textarea"
                :rows="8"
                maxlength="20000"
                show-word-limit
                placeholder="写下你的校史记忆，越具体越好"
              />
            </el-form-item>
            <el-form-item label="联系方式" prop="contact">
              <el-input v-model="form.contact" maxlength="100" placeholder="选填，便于核实内容" />
            </el-form-item>
            <el-form-item label="配图">
              <div class="contribution__upload">
                <el-image v-if="form.attachUrl" :src="form.attachUrl" fit="cover" class="contribution__upload-preview">
                  <template #error>
                    <div class="contribution__image-fallback">配图暂不可用</div>
                  </template>
                </el-image>
                <div class="contribution__upload-ops">
                  <el-upload
                    :show-file-list="false"
                    :before-upload="beforeUpload"
                    :http-request="handleUpload"
                    accept="image/*"
                  >
                    <el-button size="small" :loading="uploading">上传配图</el-button>
                  </el-upload>
                  <el-button v-if="form.attachUrl" size="small" text type="danger" @click="form.attachUrl = ''">
                    移除
                  </el-button>
                </div>
              </div>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="handleSubmit">提交投稿</el-button>
            </el-form-item>
          </el-form>
        </template>

        <template v-else>
          <p class="contribution__form-tip">登录后即可提交校史投稿，并在个人中心跟踪审核进度。</p>
          <el-button type="primary" class="contribution__login-button" @click="goLogin">去登录</el-button>
        </template>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.contribution {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1100px;
  margin: 0 auto;
}

.contribution__hero {
  padding: 28px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.contribution__title {
  margin: 0 0 10px;
  font-size: 28px;
  letter-spacing: 3px;
}

.contribution__desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
}

.contribution__layout {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.contribution__list-panel,
.contribution__form-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 22px 24px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 14px;
}

.contribution__form-panel {
  position: sticky;
  top: 20px;
}

.contribution__panel-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.contribution__panel-title {
  margin: 0;
  font-size: 17px;
}

.contribution__panel-count {
  color: #a5a5a5;
  font-size: 12px;
}

.contribution__list-body {
  min-height: 180px;
}

.contribution__list {
  display: flex;
  flex-direction: column;
  gap: 18px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.contribution__item {
  padding-bottom: 18px;
  border-bottom: 1px dashed var(--color-border);
}

.contribution__item:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.contribution__item-title {
  margin: 0 0 8px;
  font-size: 16px;
}

.contribution__item-content {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: #3a3a3a;
  font-size: 14px;
  line-height: 1.9;
  white-space: pre-wrap;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 4;
}

.contribution__item-image {
  width: 160px;
  height: 110px;
  margin-top: 10px;
  border-radius: 8px;
}

.contribution__image-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  min-height: 90px;
  color: #c6b9a8;
  font-size: 12px;
  background: linear-gradient(135deg, #f3efe8 0%, #e6ddd0 100%);
}

.contribution__item-meta {
  display: flex;
  justify-content: space-between;
  margin: 10px 0 0;
  color: #a5a5a5;
  font-size: 12px;
}

.contribution__pager {
  display: flex;
  justify-content: center;
  padding-top: 8px;
}

.contribution__form-tip {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.8;
}

.contribution__upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.contribution__upload-preview {
  width: 100%;
  height: 120px;
  border-radius: 8px;
}

.contribution__upload-ops {
  display: flex;
  align-items: center;
  gap: 8px;
}

.contribution__login-button {
  width: 100%;
}

@media (max-width: 900px) {
  .contribution__layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .contribution__form-panel {
    position: static;
  }
}
</style>
