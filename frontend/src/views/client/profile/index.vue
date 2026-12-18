<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'
import { changePasswordApi, updateProfileApi, uploadUserImageApi } from '@/api/user'
import { cancelCollectionApi, getMyCollectionPageApi } from '@/api/user/collection'
import { deleteMyContributionApi, getMyContributionPageApi } from '@/api/user/contribution'
import { deleteMyMessageApi, getMyMessagePageApi } from '@/api/user/message'
import { useUserStore } from '@/stores/user'
import type { ContributionItem, MessageItem } from '@/types/audit'
import type { CollectionItem, CollectionTargetType } from '@/types/client'
import { confirmAction } from '@/utils/confirm'
import { formatDateTime } from '@/utils/format'

/**
 * 个人中心。
 *
 * <p>四个页签：基本资料（含修改密码）、我的收藏、我的留言、我的投稿。
 * 全部数据归属由后端从 token 解析，页面不传入 userId，天然避免越权。</p>
 */
const router = useRouter()
const userStore = useUserStore()

/** 统一分页大小 */
const PAGE_SIZE = 5

const activeTab = ref<string>('profile')

/* ==================== 基本资料 ==================== */

const profileFormRef = ref<FormInstance>()
const savingProfile = ref<boolean>(false)
const uploadingAvatar = ref<boolean>(false)

const profileForm = reactive<{ nickname: string; email: string; phone: string; avatar: string }>({
  nickname: '',
  email: '',
  phone: '',
  avatar: ''
})

/** 资料校验规则，与后端 ProfileUpdateDTO 保持一致 */
const profileRules: FormRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称长度不能超过 50', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
    { max: 100, message: '邮箱长度不能超过 100', trigger: 'blur' }
  ],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

/* ==================== 修改密码 ==================== */

const passwordFormRef = ref<FormInstance>()
const changingPassword = ref<boolean>(false)

const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

/**
 * 校验确认密码与新密码是否一致。
 */
function validateConfirm(_rule: unknown, value: string, callback: (error?: Error) => void): void {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
    return
  }
  callback()
}

const passwordRules: FormRules = {
  oldPassword: [
    { required: true, message: '请输入旧密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

/* ==================== 我的收藏 ==================== */

const collections = ref<CollectionItem[]>([])
const collectionPage = ref<number>(1)
const collectionTotal = ref<number>(0)
const collectionType = ref<'' | CollectionTargetType>('')
const collectionLoading = ref<boolean>(false)

/* ==================== 我的留言 ==================== */

const myMessages = ref<MessageItem[]>([])
const messagePage = ref<number>(1)
const messageTotal = ref<number>(0)
const messageLoading = ref<boolean>(false)

/* ==================== 我的投稿 ==================== */

const myContributions = ref<ContributionItem[]>([])
const contributionPage = ref<number>(1)
const contributionTotal = ref<number>(0)
const contributionLoading = ref<boolean>(false)

/** 把仓库中的用户信息回填到资料表单 */
function fillProfile(): void {
  const info = userStore.userInfo
  if (!info) {
    return
  }
  profileForm.nickname = info.nickname ?? ''
  profileForm.email = info.email ?? ''
  profileForm.phone = info.phone ?? ''
  profileForm.avatar = info.avatar ?? ''
}

/** 从后端刷新当前用户信息（刷新后回填表单） */
async function refreshProfile(): Promise<void> {
  try {
    await userStore.loadProfile()
    fillProfile()
  } catch {
    // token 失效由请求拦截器统一跳转登录页
  }
}

/** 保存资料 */
async function handleSaveProfile(): Promise<void> {
  if (!profileFormRef.value || savingProfile.value) {
    return
  }
  const valid = await profileFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  savingProfile.value = true
  try {
    await updateProfileApi({
      nickname: profileForm.nickname.trim(),
      email: profileForm.email.trim(),
      phone: profileForm.phone.trim(),
      avatar: profileForm.avatar
    })
    await userStore.loadProfile()
    fillProfile()
    ElMessage.success('个人资料已保存')
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    savingProfile.value = false
  }
}

/**
 * 头像上传前校验。
 *
 * @param file 待上传文件
 * @returns 是否允许上传
 */
function beforeAvatarUpload(file: UploadRawFile): boolean {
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
 * 上传头像。
 *
 * @param options el-upload 上传参数
 */
async function handleAvatarUpload(options: UploadRequestOptions): Promise<void> {
  uploadingAvatar.value = true
  try {
    const result = await uploadUserImageApi(options.file)
    profileForm.avatar = result.url
    ElMessage.success('头像已上传，保存后生效')
  } catch {
    // 失败提示由请求拦截器统一处理
  } finally {
    uploadingAvatar.value = false
  }
}

/** 修改密码：成功后清空登录态并要求重新登录 */
async function handleChangePassword(): Promise<void> {
  if (!passwordFormRef.value || changingPassword.value) {
    return
  }
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  changingPassword.value = true
  try {
    await changePasswordApi({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
    await router.replace({ name: 'Login' })
  } catch {
    // 旧密码错误等提示由请求拦截器统一处理
  } finally {
    changingPassword.value = false
  }
}

/** 加载我的收藏 */
async function loadCollections(): Promise<void> {
  collectionLoading.value = true
  try {
    const result = await getMyCollectionPageApi({
      pageNum: collectionPage.value,
      pageSize: PAGE_SIZE,
      targetType: collectionType.value || undefined
    })
    collections.value = result.records
    collectionTotal.value = result.total
  } catch {
    collections.value = []
    collectionTotal.value = 0
  } finally {
    collectionLoading.value = false
  }
}

/** 收藏类型筛选变化：回到第一页 */
function handleCollectionTypeChange(): void {
  collectionPage.value = 1
  void loadCollections()
}

/**
 * 收藏翻页。
 *
 * @param page 目标页码
 */
function handleCollectionPageChange(page: number): void {
  collectionPage.value = page
  void loadCollections()
}

/**
 * 留言翻页。
 *
 * @param page 目标页码
 */
function handleMessagePageChange(page: number): void {
  messagePage.value = page
  void loadMessages()
}

/**
 * 投稿翻页。
 *
 * @param page 目标页码
 */
function handleContributionPageChange(page: number): void {
  contributionPage.value = page
  void loadContributions()
}

/** 加载我的留言 */
async function loadMessages(): Promise<void> {
  messageLoading.value = true
  try {
    const result = await getMyMessagePageApi({ pageNum: messagePage.value, pageSize: PAGE_SIZE })
    myMessages.value = result.records
    messageTotal.value = result.total
  } catch {
    myMessages.value = []
    messageTotal.value = 0
  } finally {
    messageLoading.value = false
  }
}

/** 加载我的投稿 */
async function loadContributions(): Promise<void> {
  contributionLoading.value = true
  try {
    const result = await getMyContributionPageApi({
      pageNum: contributionPage.value,
      pageSize: PAGE_SIZE
    })
    myContributions.value = result.records
    contributionTotal.value = result.total
  } catch {
    myContributions.value = []
    contributionTotal.value = 0
  } finally {
    contributionLoading.value = false
  }
}

/**
 * 取消收藏。
 *
 * @param item 收藏记录
 */
async function handleCancelCollection(item: CollectionItem): Promise<void> {
  const confirmed = await confirmAction(`确定取消收藏「${item.targetTitle || '该内容'}」吗？`)
  if (!confirmed) {
    return
  }
  try {
    await cancelCollectionApi(item.id)
    ElMessage.success('已取消收藏')
    await loadCollections()
  } catch {
    // 失败提示由请求拦截器统一处理
  }
}

/**
 * 删除我的留言。
 *
 * @param item 留言
 */
async function handleDeleteMessage(item: MessageItem): Promise<void> {
  const confirmed = await confirmAction('确定删除这条留言吗？')
  if (!confirmed) {
    return
  }
  try {
    await deleteMyMessageApi(item.id)
    ElMessage.success('留言已删除')
    await loadMessages()
  } catch {
    // 失败提示由请求拦截器统一处理
  }
}

/**
 * 删除我的投稿。
 *
 * @param item 投稿
 */
async function handleDeleteContribution(item: ContributionItem): Promise<void> {
  const confirmed = await confirmAction('确定删除这篇投稿吗？')
  if (!confirmed) {
    return
  }
  try {
    await deleteMyContributionApi(item.id)
    ElMessage.success('投稿已删除')
    await loadContributions()
  } catch {
    // 失败提示由请求拦截器统一处理
  }
}

/**
 * 审核状态文案。
 *
 * @param status 审核状态：0-待审核 1-通过 2-驳回
 */
function auditText(status: number): string {
  if (status === 1) {
    return '已通过'
  }
  if (status === 2) {
    return '已驳回'
  }
  return '待审核'
}

/**
 * 审核状态标签类型。
 *
 * @param status 审核状态
 */
function auditTagType(status: number): 'success' | 'danger' | 'warning' {
  if (status === 1) {
    return 'success'
  }
  if (status === 2) {
    return 'danger'
  }
  return 'warning'
}

/**
 * 收藏类型文案。
 *
 * @param type 收藏目标类型
 */
function targetTypeText(type: CollectionTargetType): string {
  if (type === 'ARTICLE') {
    return '文章'
  }
  if (type === 'PHOTO') {
    return '照片'
  }
  return '大事记'
}

/**
 * 收藏目标的站内跳转地址；照片暂不支持详情页，返回空。
 *
 * @param item 收藏记录
 */
function collectionLink(item: CollectionItem): string {
  if (item.targetType === 'ARTICLE') {
    return `/articles/${item.targetId}`
  }
  if (item.targetType === 'EVENT') {
    return '/history'
  }
  return ''
}

onMounted(() => {
  fillProfile()
  void refreshProfile()
  void loadCollections()
  void loadMessages()
  void loadContributions()
})
</script>

<template>
  <section class="profile">
    <header class="profile__hero">
      <el-avatar :size="64" :src="profileForm.avatar || undefined" class="profile__hero-avatar">
        {{ userStore.displayName.slice(0, 1) || 'U' }}
      </el-avatar>
      <div class="profile__hero-text">
        <h1 class="profile__hero-name">{{ userStore.displayName || '未命名用户' }}</h1>
        <p class="profile__hero-meta">
          <span>账号：{{ userStore.userInfo?.username }}</span>
          <span v-if="userStore.userInfo?.roleNames?.length">
            角色：{{ userStore.userInfo?.roleNames?.join('、') }}
          </span>
        </p>
      </div>
    </header>

    <el-tabs v-model="activeTab" class="profile__tabs">
      <el-tab-pane label="基本资料" name="profile">
        <div class="profile__grid">
          <section class="profile__card">
            <h2 class="profile__card-title">个人资料</h2>
            <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="80px">
              <el-form-item label="头像">
                <div class="profile__avatar-row">
                  <el-avatar :size="56" :src="profileForm.avatar || undefined">
                    {{ profileForm.nickname.slice(0, 1) || 'U' }}
                  </el-avatar>
                  <el-upload
                    :show-file-list="false"
                    :before-upload="beforeAvatarUpload"
                    :http-request="handleAvatarUpload"
                    accept="image/*"
                  >
                    <el-button size="small" :loading="uploadingAvatar">上传头像</el-button>
                  </el-upload>
                  <el-button v-if="profileForm.avatar" size="small" text type="danger" @click="profileForm.avatar = ''">
                    移除
                  </el-button>
                </div>
              </el-form-item>
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="profileForm.nickname" maxlength="50" placeholder="展示给其他校友的名称" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="profileForm.email" maxlength="100" placeholder="选填" />
              </el-form-item>
              <el-form-item label="手机号" prop="phone">
                <el-input v-model="profileForm.phone" maxlength="11" placeholder="选填，11 位手机号" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="savingProfile" @click="handleSaveProfile">保存资料</el-button>
              </el-form-item>
            </el-form>
          </section>

          <section class="profile__card">
            <h2 class="profile__card-title">修改密码</h2>
            <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="80px">
              <el-form-item label="旧密码" prop="oldPassword">
                <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
              </el-form-item>
              <el-form-item label="新密码" prop="newPassword">
                <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="6-32 位新密码" />
              </el-form-item>
              <el-form-item label="确认密码" prop="confirmPassword">
                <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="changingPassword" @click="handleChangePassword">
                  修改密码
                </el-button>
              </el-form-item>
            </el-form>
          </section>
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的收藏" name="collection">
        <section class="profile__card">
          <header class="profile__card-head">
            <h2 class="profile__card-title">我的收藏</h2>
            <el-select
              v-model="collectionType"
              class="profile__filter"
              placeholder="全部类型"
              clearable
              @change="handleCollectionTypeChange"
            >
              <el-option label="文章" value="ARTICLE" />
              <el-option label="照片" value="PHOTO" />
              <el-option label="大事记" value="EVENT" />
            </el-select>
          </header>

          <div v-loading="collectionLoading" class="profile__list-body">
            <el-empty v-if="!collectionLoading && collections.length === 0" description="还没有收藏内容" />
            <ul v-else class="profile__list">
              <li v-for="item in collections" :key="item.id" class="profile__list-item">
                <el-image :src="item.targetImage || ''" fit="cover" class="profile__thumb">
                  <template #error>
                    <div class="profile__thumb-fallback">收藏</div>
                  </template>
                </el-image>
                <div class="profile__list-main">
                  <div class="profile__list-title-row">
                    <el-tag size="small" effect="plain">{{ targetTypeText(item.targetType) }}</el-tag>
                    <span class="profile__list-title">{{ item.targetTitle || '目标内容已删除' }}</span>
                  </div>
                  <span class="profile__list-time">收藏于 {{ formatDateTime(item.createTime) }}</span>
                </div>
                <div class="profile__list-actions">
                  <el-button
                    v-if="collectionLink(item)"
                    link
                    type="primary"
                    @click="router.push(collectionLink(item))"
                  >
                    查看
                  </el-button>
                  <el-button link type="danger" @click="handleCancelCollection(item)">取消收藏</el-button>
                </div>
              </li>
            </ul>
          </div>

          <footer v-if="collectionTotal > PAGE_SIZE" class="profile__pager">
            <el-pagination
              :current-page="collectionPage"
              :page-size="PAGE_SIZE"
              :total="collectionTotal"
              layout="prev, pager, next"
              background
              @current-change="handleCollectionPageChange"
            />
          </footer>
        </section>
      </el-tab-pane>

      <el-tab-pane label="我的留言" name="message">
        <section class="profile__card">
          <h2 class="profile__card-title">我的留言</h2>

          <div v-loading="messageLoading" class="profile__list-body">
            <el-empty v-if="!messageLoading && myMessages.length === 0" description="还没有提交过留言" />
            <ul v-else class="profile__list">
              <li v-for="item in myMessages" :key="item.id" class="profile__list-item profile__list-item--column">
                <div class="profile__list-title-row">
                  <el-tag size="small" :type="auditTagType(item.auditStatus)">
                    {{ auditText(item.auditStatus) }}
                  </el-tag>
                  <span class="profile__list-time">{{ formatDateTime(item.createTime) }}</span>
                </div>
                <p class="profile__list-content">{{ item.content }}</p>
                <p v-if="item.auditRemark" class="profile__list-remark">审核备注：{{ item.auditRemark }}</p>
                <div class="profile__list-actions">
                  <el-button link type="danger" @click="handleDeleteMessage(item)">删除</el-button>
                </div>
              </li>
            </ul>
          </div>

          <footer v-if="messageTotal > PAGE_SIZE" class="profile__pager">
            <el-pagination
              :current-page="messagePage"
              :page-size="PAGE_SIZE"
              :total="messageTotal"
              layout="prev, pager, next"
              background
              @current-change="handleMessagePageChange"
            />
          </footer>
        </section>
      </el-tab-pane>

      <el-tab-pane label="我的投稿" name="contribution">
        <section class="profile__card">
          <h2 class="profile__card-title">我的投稿</h2>

          <div v-loading="contributionLoading" class="profile__list-body">
            <el-empty
              v-if="!contributionLoading && myContributions.length === 0"
              description="还没有提交过投稿"
            />
            <ul v-else class="profile__list">
              <li
                v-for="item in myContributions"
                :key="item.id"
                class="profile__list-item profile__list-item--column"
              >
                <div class="profile__list-title-row">
                  <el-tag size="small" :type="auditTagType(item.auditStatus)">
                    {{ auditText(item.auditStatus) }}
                  </el-tag>
                  <span class="profile__list-title">{{ item.title }}</span>
                  <span class="profile__list-time">{{ formatDateTime(item.createTime) }}</span>
                </div>
                <p class="profile__list-content">{{ item.content }}</p>
                <p v-if="item.auditRemark" class="profile__list-remark">审核备注：{{ item.auditRemark }}</p>
                <div class="profile__list-actions">
                  <el-button
                    v-if="item.articleId"
                    link
                    type="primary"
                    @click="router.push(`/articles/${item.articleId}`)"
                  >
                    查看已发布文章
                  </el-button>
                  <el-button
                    link
                    type="danger"
                    :disabled="item.auditStatus === 1"
                    @click="handleDeleteContribution(item)"
                  >
                    删除
                  </el-button>
                </div>
              </li>
            </ul>
          </div>

          <footer v-if="contributionTotal > PAGE_SIZE" class="profile__pager">
            <el-pagination
              :current-page="contributionPage"
              :page-size="PAGE_SIZE"
              :total="contributionTotal"
              layout="prev, pager, next"
              background
              @current-change="handleContributionPageChange"
            />
          </footer>
        </section>
      </el-tab-pane>
    </el-tabs>
  </section>
</template>

<style scoped>
.profile {
  display: flex;
  flex-direction: column;
  gap: 18px;
  max-width: 1080px;
  margin: 0 auto;
}

.profile__hero {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 26px 32px;
  background: linear-gradient(135deg, #2b1a17 0%, #8c1c13 100%);
  border-radius: 14px;
  color: #fff;
}

.profile__hero-avatar {
  flex: 0 0 auto;
  background: rgba(255, 255, 255, 0.18);
  color: #fff;
  font-size: 24px;
}

.profile__hero-name {
  margin: 0 0 8px;
  font-size: 24px;
  letter-spacing: 2px;
}

.profile__hero-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin: 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: 13px;
}

.profile__tabs {
  padding: 8px 24px 24px;
  background: #fff;
  border: 1px solid var(--color-border);
  border-radius: 14px;
}

.profile__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.profile__card {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px;
  border: 1px solid var(--color-border);
  border-radius: 12px;
}

.profile__card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.profile__card-title {
  margin: 0;
  font-size: 16px;
}

.profile__filter {
  width: 140px;
}

.profile__avatar-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.profile__list-body {
  min-height: 160px;
}

.profile__list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.profile__list-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px;
  border: 1px solid var(--color-border);
  border-radius: 10px;
}

.profile__list-item--column {
  flex-direction: column;
  align-items: stretch;
  gap: 8px;
}

.profile__thumb {
  flex: 0 0 88px;
  width: 88px;
  height: 62px;
  border-radius: 8px;
}

.profile__thumb-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: #c6b9a8;
  font-size: 12px;
  background: linear-gradient(135deg, #f3efe8 0%, #e6ddd0 100%);
}

.profile__list-main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.profile__list-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.profile__list-title {
  font-size: 14px;
  font-weight: 600;
}

.profile__list-time {
  margin-left: auto;
  color: #a5a5a5;
  font-size: 12px;
}

.profile__list-content {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: #3a3a3a;
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.profile__list-remark {
  margin: 0;
  color: #c45656;
  font-size: 12px;
}

.profile__list-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.profile__pager {
  display: flex;
  justify-content: flex-end;
  padding-top: 12px;
}

@media (max-width: 900px) {
  .profile__grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
