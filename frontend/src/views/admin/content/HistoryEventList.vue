<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import ImageUpload from '@/components/admin/ImageUpload.vue'
import {
  createHistoryEventApi,
  deleteHistoryEventApi,
  getHistoryEventPageApi,
  updateHistoryEventApi,
  updateHistoryEventStatusApi
} from '@/api/admin/content'
import type {
  HistoryEventItem,
  HistoryEventPayload,
  HistoryEventQuery
} from '@/types/content'
import { confirmAction } from '@/utils/confirm'

/**
 * 大事记（时间轴事件）管理。
 *
 * <p>接口：GET/POST /api/admin/history-events、PUT/DELETE /api/admin/history-events/{id}、
 * PUT /api/admin/history-events/{id}/status。</p>
 */
const loading = ref<boolean>(false)
const list = ref<HistoryEventItem[]>([])
const total = ref<number>(0)

/** 查询条件（含分页） */
const query = reactive<HistoryEventQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  year: undefined,
  status: undefined
})

const dialogVisible = ref<boolean>(false)
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 表单模型 */
const form = reactive<HistoryEventPayload>({
  year: new Date().getFullYear(),
  month: null,
  title: '',
  description: '',
  imageUrl: '',
  sort: 0,
  status: 1
})

/** 月份下拉选项 */
const monthOptions = Array.from({ length: 12 }, (_, index) => index + 1)

/** 表单校验规则 */
const rules: FormRules<HistoryEventPayload> = {
  year: [{ required: true, message: '请输入事件年份', trigger: 'change' }],
  title: [
    { required: true, message: '请输入事件标题', trigger: 'blur' },
    { max: 150, message: '标题不能超过 150 个字符', trigger: 'blur' }
  ],
  description: [{ max: 5000, message: '事件描述不能超过 5000 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/** 组装查询参数 */
function buildQuery(): HistoryEventQuery {
  const params: HistoryEventQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.year) {
    params.year = query.year
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  return params
}

/** 加载大事记分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getHistoryEventPageApi(buildQuery())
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
  query.year = undefined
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
    year: new Date().getFullYear(),
    month: null,
    title: '',
    description: '',
    imageUrl: '',
    sort: 0,
    status: 1
  })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前事件
 */
function openEdit(row: HistoryEventItem): void {
  editingId.value = row.id
  Object.assign(form, {
    year: row.year,
    month: row.month,
    title: row.title,
    description: row.description ?? '',
    imageUrl: row.imageUrl ?? '',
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
  const payload: HistoryEventPayload = { ...form }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateHistoryEventApi(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createHistoryEventApi(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 展示 / 隐藏事件。
 *
 * @param row 当前事件
 */
async function toggleStatus(row: HistoryEventItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  try {
    await updateHistoryEventStatusApi(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已展示' : '已隐藏')
  } catch {
    // 失败保持原状态
  }
}

/**
 * 删除事件。
 *
 * @param row 当前事件
 */
async function removeEvent(row: HistoryEventItem): Promise<void> {
  const confirmed = await confirmAction(`确定删除大事记「${row.title}」吗？删除后不可恢复。`)
  if (!confirmed) {
    return
  }
  await deleteHistoryEventApi(row.id)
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
        placeholder="按标题或描述搜索"
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-input-number
        v-model="query.year"
        :min="1000"
        :max="9999"
        :controls="false"
        placeholder="年份"
        style="width: 120px"
      />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="展示" :value="1" />
        <el-option label="隐藏" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增大事记</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column label="时间" width="120" align="center">
        <template #default="{ row }">
          <span>{{ row.year }} 年{{ row.month ? ` ${row.month} 月` : '' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="事件标题" min-width="200" show-overflow-tooltip />
      <el-table-column prop="description" label="事件描述" min-width="240" show-overflow-tooltip />
      <el-table-column label="配图" width="90" align="center">
        <template #default="{ row }">
          <el-image
            v-if="row.imageUrl"
            :src="row.imageUrl"
            fit="cover"
            style="width: 56px; height: 40px; border-radius: 4px"
            :preview-src-list="[row.imageUrl]"
            preview-teleported
          />
          <span v-else class="event-table__muted">无</span>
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
          <el-button link type="danger" @click="removeEvent(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无大事记数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑大事记' : '新增大事记'"
      width="680px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="年份" prop="year">
          <el-input-number v-model="form.year" :min="1000" :max="9999" />
          <span class="event-form__hint">必填，如 1958</span>
        </el-form-item>
        <el-form-item label="月份" prop="month">
          <el-select v-model="form.month" placeholder="可不填" clearable style="width: 160px">
            <el-option v-for="month in monthOptions" :key="month" :label="`${month} 月`" :value="month" />
          </el-select>
        </el-form-item>
        <el-form-item label="事件标题" prop="title">
          <el-input v-model="form.title" maxlength="150" show-word-limit placeholder="请输入事件标题" />
        </el-form-item>
        <el-form-item label="事件描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            maxlength="5000"
            show-word-limit
            placeholder="请输入事件详细描述"
          />
        </el-form-item>
        <el-form-item label="配图" prop="imageUrl">
          <ImageUpload v-model="form.imageUrl" :height="120" />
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
.event-table__muted {
  color: #9a9a9a;
  font-size: 12px;
}

.event-form__hint {
  margin-left: 12px;
  color: #9a9a9a;
  font-size: 12px;
}
</style>
