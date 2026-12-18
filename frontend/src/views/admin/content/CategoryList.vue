<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import {
  createCategoryApi,
  deleteCategoryApi,
  getCategoryListApi,
  updateCategoryApi
} from '@/api/admin/content'
import type { CategoryItem, CategoryPayload } from '@/types/content'
import { confirmAction } from '@/utils/confirm'

/**
 * 栏目管理。
 *
 * <p>接口：GET/POST /api/admin/categories、PUT/DELETE /api/admin/categories/{id}。
 * 后端返回全量栏目（不分页），前端按页大小做本地分页，保持与其他内容页一致的操作体验。</p>
 */
const keyword = ref<string>('')
const list = ref<CategoryItem[]>([])
const loading = ref<boolean>(false)

/** 本地分页参数 */
const pageNum = ref<number>(1)
const pageSize = ref<number>(10)

/** 当前页数据 */
const pagedList = computed<CategoryItem[]>(() => {
  const start = (pageNum.value - 1) * pageSize.value
  return list.value.slice(start, start + pageSize.value)
})

const dialogVisible = ref<boolean>(false)
/** 正在编辑的栏目ID，空串表示新增 */
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 表单模型 */
const form = reactive<CategoryPayload>({
  name: '',
  description: '',
  sort: 0,
  status: 1
})

/** 表单校验规则 */
const rules: FormRules<CategoryPayload> = {
  name: [
    { required: true, message: '请输入栏目名称', trigger: 'blur' },
    { max: 50, message: '栏目名称不能超过 50 个字符', trigger: 'blur' }
  ],
  description: [{ max: 255, message: '栏目描述不能超过 255 个字符', trigger: 'blur' }],
  sort: [{ required: true, message: '请输入排序值', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/** 加载栏目列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    list.value = await getCategoryListApi(keyword.value.trim() ? { keyword: keyword.value.trim() } : undefined)
    const maxPage = Math.max(1, Math.ceil(list.value.length / pageSize.value))
    if (pageNum.value > maxPage) {
      pageNum.value = maxPage
    }
  } finally {
    loading.value = false
  }
}

/** 查询（重置到第一页） */
function handleSearch(): void {
  pageNum.value = 1
  void loadList()
}

/** 重置查询条件 */
function handleReset(): void {
  keyword.value = ''
  handleSearch()
}

/**
 * 分页变化。
 *
 * @param page 新页码
 * @param size 新每页条数
 */
function handlePageChange(page: number, size: number): void {
  pageNum.value = page
  pageSize.value = size
}

/** 打开新增弹窗 */
function openCreate(): void {
  editingId.value = ''
  Object.assign(form, { name: '', description: '', sort: 0, status: 1 })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前栏目
 */
function openEdit(row: CategoryItem): void {
  editingId.value = row.id
  Object.assign(form, {
    name: row.name,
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
      await updateCategoryApi(editingId.value, { ...form })
      ElMessage.success('修改成功')
    } else {
      await createCategoryApi({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 启用 / 停用栏目。
 *
 * @param row 当前栏目
 */
async function toggleStatus(row: CategoryItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  try {
    await updateCategoryApi(row.id, {
      name: row.name,
      description: row.description ?? '',
      sort: row.sort,
      status: target
    })
    row.status = target
    ElMessage.success(target === 1 ? '已启用' : '已停用')
  } catch {
    // 失败保持原状态，错误提示由拦截器统一处理
  }
}

/**
 * 删除栏目。
 *
 * @param row 当前栏目
 */
async function removeCategory(row: CategoryItem): Promise<void> {
  const confirmed = await confirmAction(`确定删除栏目「${row.name}」吗？分类下有文章时无法删除。`)
  if (!confirmed) {
    return
  }
  await deleteCategoryApi(row.id)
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
    :total="list.length"
    :page-num="pageNum"
    :page-size="pageSize"
    @page-change="handlePageChange"
  >
    <template #search>
      <el-input
        v-model="keyword"
        placeholder="按栏目名称搜索"
        clearable
        style="width: 240px"
        @keyup.enter="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增栏目</el-button>
    </template>

    <el-table :data="pagedList" stripe border>
      <el-table-column prop="name" label="栏目名称" min-width="140" />
      <el-table-column prop="description" label="栏目描述" min-width="220" show-overflow-tooltip />
      <el-table-column prop="articleCount" label="文章数" width="90" align="center">
        <template #default="{ row }">
          <span>{{ row.articleCount ?? 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status"
            :active-value="1"
            :inactive-value="0"
            @change="toggleStatus(row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="removeCategory(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无栏目数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑栏目' : '新增栏目'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="栏目名称" prop="name">
          <el-input v-model="form.name" maxlength="50" show-word-limit placeholder="请输入栏目名称" />
        </el-form-item>
        <el-form-item label="栏目描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请输入栏目描述"
          />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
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
