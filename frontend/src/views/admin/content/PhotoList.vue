<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import ImageUpload from '@/components/admin/ImageUpload.vue'
import {
  createPhotoApi,
  deletePhotoApi,
  getAlbumPageApi,
  getPhotoPageApi,
  updatePhotoApi,
  updatePhotoStatusApi
} from '@/api/admin/content'
import type { AlbumItem, PhotoItem, PhotoPayload, PhotoQuery } from '@/types/content'
import { confirmAction } from '@/utils/confirm'

/**
 * 照片管理。
 *
 * <p>接口：GET/POST /api/admin/photos、PUT/DELETE /api/admin/photos/{id}、
 * PUT /api/admin/photos/{id}/status；相册下拉复用 /api/admin/albums。</p>
 */
const loading = ref<boolean>(false)
const list = ref<PhotoItem[]>([])
const total = ref<number>(0)
const albumOptions = ref<AlbumItem[]>([])

/** 查询条件（含分页） */
const query = reactive<PhotoQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  albumId: undefined,
  status: undefined
})

const dialogVisible = ref<boolean>(false)
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 表单模型 */
const form = reactive<PhotoPayload>({
  albumId: '',
  title: '',
  imageUrl: '',
  description: '',
  shootYear: null,
  sort: 0,
  status: 1
})

/** 表单校验规则 */
const rules: FormRules<PhotoPayload> = {
  albumId: [{ required: true, message: '请选择所属相册', trigger: 'change' }],
  title: [{ max: 150, message: '图片标题不能超过 150 个字符', trigger: 'blur' }],
  imageUrl: [{ required: true, message: '请上传图片或填写图片地址', trigger: 'change' }],
  description: [{ max: 500, message: '图片说明不能超过 500 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/** 组装查询参数 */
function buildQuery(): PhotoQuery {
  const params: PhotoQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.albumId) {
    params.albumId = query.albumId
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  return params
}

/** 加载照片分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getPhotoPageApi(buildQuery())
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

/** 加载相册下拉（一次取 100 条，覆盖课程设计数据量） */
async function loadAlbums(): Promise<void> {
  const result = await getAlbumPageApi({ pageNum: 1, pageSize: 100 })
  albumOptions.value = result.records
}

/** 查询 */
function handleSearch(): void {
  query.pageNum = 1
  void loadList()
}

/** 重置查询条件 */
function handleReset(): void {
  query.keyword = ''
  query.albumId = undefined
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
  Object.assign(form, {
    albumId: query.albumId ?? '',
    title: '',
    imageUrl: '',
    description: '',
    shootYear: null,
    sort: 0,
    status: 1
  })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前照片
 */
function openEdit(row: PhotoItem): void {
  editingId.value = row.id
  Object.assign(form, {
    albumId: row.albumId,
    title: row.title ?? '',
    imageUrl: row.imageUrl,
    description: row.description ?? '',
    shootYear: row.shootYear,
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
  const payload: PhotoPayload = { ...form }
  submitting.value = true
  try {
    if (editingId.value) {
      await updatePhotoApi(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createPhotoApi(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 展示 / 隐藏照片。
 *
 * @param row 当前照片
 */
async function toggleStatus(row: PhotoItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  try {
    await updatePhotoStatusApi(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已展示' : '已隐藏')
  } catch {
    // 失败保持原状态
  }
}

/**
 * 删除照片。
 *
 * @param row 当前照片
 */
async function removePhoto(row: PhotoItem): Promise<void> {
  const confirmed = await confirmAction('确定删除这张照片吗？删除后不可恢复。')
  if (!confirmed) {
    return
  }
  await deletePhotoApi(row.id)
  ElMessage.success('删除成功')
  await loadList()
}

onMounted(() => {
  void loadAlbums()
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
        placeholder="按图片标题或说明搜索"
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.albumId" placeholder="全部相册" clearable style="width: 180px">
        <el-option v-for="item in albumOptions" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="展示" :value="1" />
        <el-option label="隐藏" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增照片</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column label="图片" width="90" align="center">
        <template #default="{ row }">
          <el-image
            :src="row.imageUrl"
            fit="cover"
            style="width: 60px; height: 40px; border-radius: 4px"
            :preview-src-list="[row.imageUrl]"
            preview-teleported
          />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="图片标题" min-width="140" show-overflow-tooltip />
      <el-table-column prop="albumName" label="所属相册" width="120" />
      <el-table-column prop="shootYear" label="拍摄年份" width="90" align="center">
        <template #default="{ row }">
          <span>{{ row.shootYear ?? '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="图片说明" min-width="150" show-overflow-tooltip />
      <el-table-column prop="sort" label="排序" width="70" align="center" />
      <el-table-column label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status"
            :active-value="1"
            :inactive-value="0"
            @change="toggleStatus(row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="130" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="removePhoto(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无照片数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑照片' : '新增照片'"
      width="640px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属相册" prop="albumId">
          <el-select v-model="form.albumId" placeholder="请选择相册" style="width: 240px">
            <el-option v-for="item in albumOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="图片" prop="imageUrl">
          <ImageUpload v-model="form.imageUrl" :height="160" tip="支持 jpg/png/gif/webp，单张不超过 5MB" />
        </el-form-item>
        <el-form-item label="图片标题" prop="title">
          <el-input v-model="form.title" maxlength="150" show-word-limit placeholder="请输入图片标题" />
        </el-form-item>
        <el-form-item label="图片说明" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            placeholder="请输入图片说明"
          />
        </el-form-item>
        <el-form-item label="拍摄年份" prop="shootYear">
          <el-input-number v-model="form.shootYear" :min="1000" :max="9999" placeholder="可不填" />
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
