<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import ImageUpload from '@/components/admin/ImageUpload.vue'
import {
  createAlbumApi,
  deleteAlbumApi,
  getAlbumPageApi,
  updateAlbumApi,
  updateAlbumStatusApi
} from '@/api/admin/content'
import type { AlbumItem, AlbumPayload, AlbumQuery } from '@/types/content'
import { confirmAction } from '@/utils/confirm'

/**
 * 相册管理。
 *
 * <p>接口：GET/POST /api/admin/albums、PUT/DELETE /api/admin/albums/{id}、
 * PUT /api/admin/albums/{id}/status；相册下有照片时后端拒绝删除。</p>
 */
const loading = ref<boolean>(false)
const list = ref<AlbumItem[]>([])
const total = ref<number>(0)

/** 查询条件（含分页） */
const query = reactive<AlbumQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: undefined
})

const dialogVisible = ref<boolean>(false)
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 表单模型 */
const form = reactive<AlbumPayload>({
  name: '',
  coverUrl: '',
  description: '',
  sort: 0,
  status: 1
})

/** 表单校验规则 */
const rules: FormRules<AlbumPayload> = {
  name: [
    { required: true, message: '请输入相册名称', trigger: 'blur' },
    { max: 100, message: '相册名称不能超过 100 个字符', trigger: 'blur' }
  ],
  description: [{ max: 500, message: '相册描述不能超过 500 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/** 组装查询参数 */
function buildQuery(): AlbumQuery {
  const params: AlbumQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  return params
}

/** 加载相册分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getAlbumPageApi(buildQuery())
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

/** 查询 */
function handleSearch(): void {
  query.pageNum = 1
  void loadList()
}

/** 重置查询条件 */
function handleReset(): void {
  query.keyword = ''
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

/** 打开新增弹窗 */
function openCreate(): void {
  editingId.value = ''
  Object.assign(form, { name: '', coverUrl: '', description: '', sort: 0, status: 1 })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前相册
 */
function openEdit(row: AlbumItem): void {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
    coverUrl: row.coverUrl ?? '',
    description: row.description ?? '',
    sort: row.sort,
    status: row.status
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
  submitting.value = true
  try {
    if (editingId.value) {
      await updateAlbumApi(editingId.value, { ...form })
      ElMessage.success('修改成功')
    } else {
      await createAlbumApi({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 展示 / 隐藏相册。
 *
 * @param row 当前相册
 */
async function toggleStatus(row: AlbumItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  try {
    await updateAlbumStatusApi(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已展示' : '已隐藏')
  } catch {
    // 失败保持原状态
  }
}

/**
 * 删除相册。
 *
 * @param row 当前相册
 */
async function removeAlbum(row: AlbumItem): Promise<void> {
  const confirmed = await confirmAction(
    `确定删除相册「${row.name}」吗？相册下存在照片时无法删除，请先移除照片。`
  )
  if (!confirmed) {
    return
  }
  await deleteAlbumApi(row.id)
  ElMessage.success('删除成功')
  await loadList()
}

onMounted(() => {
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
        placeholder="按相册名称或描述搜索"
        clearable
        style="width: 240px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="展示" :value="1" />
        <el-option label="隐藏" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增相册</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column label="封面" width="100" align="center">
        <template #default="{ row }">
          <el-image
            v-if="row.coverUrl"
            :src="row.coverUrl"
            fit="cover"
            style="width: 64px; height: 44px; border-radius: 4px"
            :preview-src-list="[row.coverUrl]"
            preview-teleported
          />
          <span v-else class="album-table__muted">无</span>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="相册名称" min-width="160" />
      <el-table-column prop="description" label="相册描述" min-width="240" show-overflow-tooltip />
      <el-table-column prop="photoCount" label="照片数" width="90" align="center">
        <template #default="{ row }">
          <span>{{ row.photoCount ?? 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status"
            :active-value="1"
            :inactive-value="0"
            @change="toggleStatus(row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="removeAlbum(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无相册数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑相册' : '新增相册'"
      width="620px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="相册名称" prop="name">
          <el-input v-model="form.name" maxlength="100" show-word-limit placeholder="请输入相册名称" />
        </el-form-item>
        <el-form-item label="封面图" prop="coverUrl">
          <ImageUpload v-model="form.coverUrl" :height="120" tip="建议尺寸 800×600" />
        </el-form-item>
        <el-form-item label="相册描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="请输入相册描述"
          />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">展示</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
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
.album-table__muted {
  color: #9a9a9a;
  font-size: 12px;
}
</style>
