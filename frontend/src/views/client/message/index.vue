<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { getPublicMessagePageApi } from '@/api/public/message'
import { submitMessageApi } from '@/api/user/message'
import { useUserStore } from '@/stores/user'
import type { MessageItem } from '@/types/audit'
import type { MessageSubmitPayload } from '@/types/client'
import { formatDateTime } from '@/utils/format'

/**
 * 校友留言板。
 *
 * <p>左侧展示审核通过的公开留言，右侧为留言提交区：未登录展示登录引导，
 * 登录后可提交，提交后进入待审核状态，审核通过才会在此展示。</p>
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const messages = ref<MessageItem[]>([])
const pageNum = ref<number>(1)
const pageSize = ref<number>(8)
const total = ref<number>(0)
const loading = ref<boolean>(false)
const errorMessage = ref<string>('')

const formRef = ref<FormInstance>()
const submitting = ref<boolean>(false)
const form = reactive<MessageSubmitPayload>({ content: '' })

/** 留言校验规则 */
const rules: FormRules<MessageSubmitPayload> = {
  content: [
    { required: true, message: '请输入留言内容', trigger: 'blur' },
    { min: 2, max: 1000, message: '留言内容为 2-1000 字', trigger: 'blur' }
  ]
}

/** 加载公开留言 */
async function loadMessages(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getPublicMessagePageApi({
      pageNum: pageNum.value,
      pageSize: pageSize.value
    })
    messages.value = result.records
    total.value = result.total
  } catch {
    messages.value = []
    total.value = 0
    errorMessage.value = '留言加载失败，请稍后重试'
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
  void loadMessages()
}

/** 未登录时跳转登录页并携带回跳地址 */
async function goLogin(): Promise<void> {
  await router.push({ name: 'Login', query: { redirect: route.fullPath } })
}

/** 提交留言 */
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
    await submitMessageApi({ content: form.content.trim() })
    ElMessage.success('留言已提交，审核通过后展示')
    form.content = ''
    formRef.value.resetFields()
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadMessages()
})
</script>

<template>
  <section class="message">
    <header class="message__hero">
      <h1 class="message__title">校友留言板</h1>
      <p class="message__desc">留下你与母校的故事与祝福，审核通过后即可与大家见面。</p>
    </header>

    <div class="message__layout">
      <div class="message__list-panel">
        <header class="message__panel-head">
          <h2 class="message__panel-title">最新留言</h2>
          <span class="message__panel-count">共 {{ total }} 条</span>
        </header>

        <div v-loading="loading" class="message__list-body">
          <el-result v-if="errorMessage" icon="error" title="加载失败" :sub-title="errorMessage">
            <template #extra>
              <el-button type="primary" @click="loadMessages">重新加载</el-button>
            </template>
          </el-result>

          <el-empty v-else-if="!loading && messages.length === 0" description="还没有留言，来写下第一条吧" />

          <ul v-else class="message__list">
            <li v-for="item in messages" :key="item.id" class="message__item">
              <el-avatar :size="42" :src="item.avatar || undefined" class="message__avatar">
                {{ (item.nickname || '校友').slice(0, 1) }}
              </el-avatar>
              <div class="message__item-body">
                <div class="message__item-head">
                  <span class="message__nickname">{{ item.nickname || '匿名校友' }}</span>
                  <span class="message__time">{{ formatDateTime(item.createTime) }}</span>
                </div>
                <p class="message__content">{{ item.content }}</p>
              </div>
            </li>
          </ul>
        </div>

        <footer v-if="total > pageSize" class="message__pager">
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

      <aside class="message__form-panel">
        <h2 class="message__panel-title">写下留言</h2>

        <template v-if="userStore.isLoggedIn">
          <p class="message__form-tip">
            当前登录：{{ userStore.displayName }}，留言提交后需管理员审核。
          </p>
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-position="top"
            @submit.prevent
          >
            <el-form-item label="留言内容" prop="content">
              <el-input
                v-model="form.content"
                type="textarea"
                :rows="6"
                maxlength="1000"
                show-word-limit
                placeholder="写下你想对母校说的话"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="handleSubmit">
                提交留言
              </el-button>
            </el-form-item>
          </el-form>
        </template>

        <template v-else>
          <p class="message__form-tip">登录后即可提交留言，留言通过审核后会展示在左侧列表。</p>
          <el-button type="primary" class="message__login-button" @click="goLogin">去登录</el-button>
        </template>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.message {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1100px;
  margin: 0 auto;
}

.message__hero {
  padding: 28px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.message__title {
  margin: 0 0 10px;
  font-size: 28px;
  letter-spacing: 3px;
}

.message__desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 14px;
}

.message__layout {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

.message__list-panel,
.message__form-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 22px 24px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 14px;
}

.message__form-panel {
  position: sticky;
  top: 20px;
}

.message__panel-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.message__panel-title {
  margin: 0;
  font-size: 17px;
}

.message__panel-count {
  color: #a5a5a5;
  font-size: 12px;
}

.message__list-body {
  min-height: 180px;
}

.message__list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.message__item {
  display: flex;
  gap: 14px;
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--color-border);
}

.message__item:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.message__avatar {
  flex: 0 0 auto;
  background: #8c1c13;
  color: #fff;
}

.message__item-body {
  flex: 1;
  min-width: 0;
}

.message__item-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}

.message__nickname {
  font-size: 14px;
  font-weight: 600;
}

.message__time {
  color: #a5a5a5;
  font-size: 12px;
}

.message__content {
  margin: 6px 0 0;
  color: #3a3a3a;
  font-size: 14px;
  line-height: 1.9;
  white-space: pre-wrap;
}

.message__pager {
  display: flex;
  justify-content: center;
  padding-top: 8px;
}

.message__form-tip {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.8;
}

.message__login-button {
  width: 100%;
}

@media (max-width: 900px) {
  .message__layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .message__form-panel {
    position: static;
  }
}
</style>
