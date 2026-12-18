<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import ImageUpload from '@/components/admin/ImageUpload.vue'
import {
  createBannerApi,
  deleteBannerApi,
  getBannerPageApi,
  updateBannerApi,
  updateBannerStatusApi
} from '@/api/admin/content'
import type { BannerItem, BannerPayload, BannerQuery } from '@/types/content'
import { confirmAction } from '@/utils/confirm'

/**
 * 轮播图管理。
 *
 * <p>接口：GET/POST /api/admin/banners、PUT/DELETE /api/admin/banners/{id}、
 * PUT /api/admin/banners/{id}/status。</p>
 */
const loading = ref<boolean>(false)
const list = ref<BannerItem[]>([])
const total = ref<number>(0)

/** 查询条件（含分页） */
const query = reactive<BannerQuery>({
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
const form = reactive<BannerPayload>({
  title: '',
  imageUrl: '',
  linkUrl: '',
  sort: 0,
  status: 1
})

/** 表单校验规则 */
const rules: FormRules<BannerPayload> = {
  title: [
    { required: true, message: '请输入轮播标题', trigger: 'blur' },
    { max: 100, message: '轮播标题不能超过 100 个字符', trigger: 'blur' }
  ],
  imageUrl: [{ required: true, message: '请上传轮播图片或填写图片地址', trigger: 'change' }],
  linkUrl: [{ max: 255, message: '跳转链接不能超过 255 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/** 组装查询参数 */
function buildQuery(): BannerQuery {
  const params: BannerQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  return params
}

/** 加载轮播图分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getBannerPageApi(buildQuery())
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
  Object.assign(form, { title: '', imageUrl: '', linkUrl: '', sort: 0, status: 1 })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前轮播图
 */
function openEdit(row: BannerItem): void {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title,
    imageUrl: row.imageUrl,
    linkUrl: row.linkUrl ?? '',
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
      await updateBannerApi(editingId.value, { ...form })
      ElMessage.success('修改成功')
    } else {
      await createBannerApi({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 展示 / 隐藏轮播图。
 *
 * @param row 当前轮播图
 */
async function toggleStatus(row: BannerItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  try {
    await updateBannerStatusApi(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已展示' : '已隐藏')
  } catch {
    // 失败保持原状态
  }
}

/**
 * 删除轮播图。
 *
 * @param row 当前轮播图
 */
async function removeBanner(row: BannerItem): Promise<void> {
  const confirmed = await confirmAction(`确定删除轮播图「${row.title}」吗？删除后不可恢复。`)
  if (!confirmed) {
    return
  }
  await deleteBannerApi(row.id)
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
        placeholder="按轮播标题搜索"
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
      <el-button type="primary" @click="openCreate">新增轮播图</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column label="图片" width="130" align="center">
        <template #default="{ row }">
          <el-image
            :src="row.imageUrl"
            fit="cover"
            style="width: 96px; height: 54px; border-radius: 4px"
            :preview-src-list="[row.imageUrl]"
            preview-teleported
          />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="轮播标题" min-width="180" show-overflow-tooltip />
      <el-table-column prop="linkUrl" label="跳转链接" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.linkUrl || '—' }}</span>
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
          <el-button link type="danger" @click="removeBanner(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无轮播图数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑轮播图' : '新增轮播图'"
      width="620px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="轮播标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="请输入轮播标题" />
        </el-form-item>
        <el-form-item label="轮播图片" prop="imageUrl">
          <ImageUpload v-model="form.imageUrl" :height="160" tip="建议尺寸 1920×640" />
        </el-form-item>
        <el-form-item label="跳转链接" prop="linkUrl">
          <el-input v-model="form.linkUrl" maxlength="255" placeholder="可为前台路由，如 /timeline" />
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
