<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import ImageUpload from '@/components/admin/ImageUpload.vue'
import RichEditor from '@/components/admin/RichEditor.vue'
import {
  createArticleApi,
  deleteArticleApi,
  getArticleDetailApi,
  getArticlePageApi,
  getCategoryListApi,
  updateArticleApi,
  updateArticleStatusApi
} from '@/api/admin/content'
import type { ArticleItem, ArticlePayload, ArticleQuery, CategoryItem } from '@/types/content'
import { confirmAction } from '@/utils/confirm'
import { formatDateTime } from '@/utils/format'

/**
 * 文章管理。
 *
 * <p>接口：GET/POST /api/admin/articles、GET/PUT/DELETE /api/admin/articles/{id}、
 * PUT /api/admin/articles/{id}/status；栏目下拉复用 /api/admin/categories。
 * 正文使用 wangEditor 富文本编辑，封面使用 el-upload 上传。</p>
 */
const loading = ref<boolean>(false)
const list = ref<ArticleItem[]>([])
const total = ref<number>(0)
const categoryOptions = ref<CategoryItem[]>([])

/** 查询条件（含分页） */
const query = reactive<ArticleQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  categoryId: undefined,
  status: undefined
})

const dialogVisible = ref<boolean>(false)
/** 正在编辑的文章ID，空串表示新增 */
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 文章表单模型 */
interface ArticleFormState extends ArticlePayload {
  id: string
}

const form = reactive<ArticleFormState>({
  id: '',
  title: '',
  categoryId: '',
  coverUrl: '',
  summary: '',
  content: '',
  author: '',
  status: 0,
  isTop: 0
})

/** 表单校验规则 */
const rules: FormRules<ArticlePayload> = {
  title: [
    { required: true, message: '请输入文章标题', trigger: 'blur' },
    { max: 150, message: '标题不能超过 150 个字符', trigger: 'blur' }
  ],
  categoryId: [{ required: true, message: '请选择所属栏目', trigger: 'change' }],
  summary: [{ max: 500, message: '摘要不能超过 500 个字符', trigger: 'blur' }],
  author: [{ max: 50, message: '作者不能超过 50 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/**
 * 组装查询参数，过滤空条件，避免后端收到空字符串。
 */
function buildQuery(): ArticleQuery {
  const params: ArticleQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.categoryId) {
    params.categoryId = query.categoryId
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  return params
}

/** 加载文章分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getArticlePageApi(buildQuery())
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

/** 加载栏目下拉选项 */
async function loadCategories(): Promise<void> {
  categoryOptions.value = await getCategoryListApi()
}

/** 查询 */
function handleSearch(): void {
  query.pageNum = 1
  void loadList()
}

/** 重置查询条件 */
function handleReset(): void {
  query.keyword = ''
  query.categoryId = undefined
  query.status = undefined
  handleSearch()
}

/**
 * 分页变化。
 *
 * @param page 新页码
 * @param size 新每页条数
 */
function handlePageChange(page: number, size: number): void {
  query.pageNum = page
  query.pageSize = size
  void loadList()
}

/** 判断富文本是否为空（仅有空标签或 &nbsp;） */
function isBlankHtml(html: string): boolean {
  return html
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/g, '')
    .trim().length === 0
}

/** 打开新增弹窗 */
function openCreate(): void {
  editingId.value = ''
  Object.assign(form, {
    id: '',
    title: '',
    categoryId: '',
    coverUrl: '',
    summary: '',
    content: '',
    author: '',
    status: 0,
    isTop: 0
  })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗：先拉取详情回显正文。
 *
 * @param row 当前文章
 */
async function openEdit(row: ArticleItem): Promise<void> {
  const detail = await getArticleDetailApi(row.id)
  editingId.value = detail.id
  Object.assign(form, {
    id: detail.id,
    title: detail.title,
    categoryId: detail.categoryId,
    coverUrl: detail.coverUrl ?? '',
    summary: detail.summary ?? '',
    content: detail.content ?? '',
    author: detail.author ?? '',
    status: detail.status,
    isTop: detail.isTop
  })
  dialogVisible.value = true
}

/** 提交表单 */
async function submitForm(): Promise<void> {
  if (!formRef.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  if (isBlankHtml(form.content)) {
    ElMessage.warning('请输入文章正文')
    return
  }
  const payload: ArticlePayload = {
    title: form.title,
    categoryId: form.categoryId,
    coverUrl: form.coverUrl,
    summary: form.summary,
    content: form.content,
    author: form.author,
    status: form.status,
    isTop: form.isTop
  }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateArticleApi(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createArticleApi(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 发布 / 下架文章。
 *
 * @param row 当前文章
 */
async function togglePublish(row: ArticleItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  if (target === 0) {
    const confirmed = await confirmAction(`确定下架文章「${row.title}」吗？下架后前台不再展示。`)
    if (!confirmed) {
      return
    }
  }
  await updateArticleStatusApi(row.id, target)
  ElMessage.success(target === 1 ? '已发布' : '已下架')
  await loadList()
}

/**
 * 删除文章。
 *
 * @param row 当前文章
 */
async function removeArticle(row: ArticleItem): Promise<void> {
  const confirmed = await confirmAction(`确定删除文章「${row.title}」吗？删除后不可恢复。`)
  if (!confirmed) {
    return
  }
  await deleteArticleApi(row.id)
  ElMessage.success('删除成功')
  await loadList()
}

onMounted(() => {
  void loadCategories()
  void loadList()
})
</script>

<template>
  <TablePage
    :loading="loading"
    :total="total"
    :page-num="query.pageNum ?? 1"
    :page-size="query.pageSize ?? 10"
    @page-change="handlePageChange"
  >
    <template #search>
      <el-input
        v-model="query.keyword"
        placeholder="按标题或摘要搜索"
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.categoryId" placeholder="全部栏目" clearable style="width: 160px">
        <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="草稿" :value="0" />
        <el-option label="已发布" :value="1" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增文章</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column label="封面" width="90" align="center">
        <template #default="{ row }">
          <el-image
            v-if="row.coverUrl"
            :src="row.coverUrl"
            fit="cover"
            style="width: 56px; height: 38px; border-radius: 4px"
            :preview-src-list="[row.coverUrl]"
            preview-teleported
          />
          <span v-else class="article-table__muted">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
      <el-table-column prop="categoryName" label="栏目" width="100" />
      <el-table-column prop="author" label="作者" width="90" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">
            {{ row.status === 1 ? '已发布' : '草稿' }}
          </el-tag>
          <el-tag v-if="row.isTop === 1" type="warning" class="article-table__top">置顶</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="viewCount" label="浏览" width="60" align="center" />
      <el-table-column prop="publishTime" label="发布时间" width="170">
        <template #default="{ row }">
          <span>{{ formatDateTime(row.publishTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="warning" @click="togglePublish(row)">
            {{ row.status === 1 ? '下架' : '发布' }}
          </el-button>
          <el-button link type="danger" @click="removeArticle(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无文章数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑文章' : '新增文章'"
      width="900px"
      top="6vh"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="150" show-word-limit placeholder="请输入文章标题" />
        </el-form-item>
        <el-form-item label="所属栏目" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择栏目" style="width: 240px">
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面图" prop="coverUrl">
          <ImageUpload v-model="form.coverUrl" :height="120" tip="建议尺寸 750×420，支持 jpg/png/webp" />
        </el-form-item>
        <el-form-item label="摘要" prop="summary">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="2"
            maxlength="500"
            show-word-limit
            placeholder="用于列表展示的摘要"
          />
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <RichEditor v-model="form.content" :height="320" />
        </el-form-item>
        <el-form-item label="作者" prop="author">
          <el-input v-model="form.author" maxlength="50" placeholder="留空自动填写当前操作人" style="width: 240px" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">草稿</el-radio>
            <el-radio :value="1">发布</el-radio>
          </el-radio-group>
          <span class="article-form__inline">
            <span>置顶</span>
            <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
          </span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </TablePage>
</template>

<style scoped>
.article-table__muted {
  color: #9a9a9a;
  font-size: 12px;
}

.article-table__top {
  margin-left: 4px;
}

.article-form__inline {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-left: 24px;
  color: var(--color-text-secondary);
  font-size: 13px;
}
</style>
