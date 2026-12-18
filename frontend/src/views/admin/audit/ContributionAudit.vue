<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import {
  auditContributionApi,
  deleteContributionApi,
  getContributionPageApi
} from '@/api/admin/audit'
import { getCategoryListApi } from '@/api/admin/content'
import type {
  AuditResult,
  AuditStatus,
  ContributionItem,
  ContributionQuery
} from '@/types/audit'
import type { CategoryItem } from '@/types/content'
import { useUserStore } from '@/stores/user'
import { confirmAction } from '@/utils/confirm'
import { formatDateTime } from '@/utils/format'

/**
 * 投稿审核。
 *
 * <p>接口：GET /api/admin/contributions、PUT /api/admin/contributions/{id}/audit、
 * DELETE /api/admin/contributions/{id}。通过时可选择转为文章草稿（需选择栏目）；
 * 驳回必须填写原因。删除按钮按权限码 admin:contribution:delete 控制。</p>
 */
const userStore = useUserStore()

const loading = ref<boolean>(false)
const list = ref<ContributionItem[]>([])
const total = ref<number>(0)
const categoryOptions = ref<CategoryItem[]>([])

/** 查询条件（含分页） */
const query = reactive<ContributionQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  auditStatus: undefined
})

/** 详情弹窗 */
const detailVisible = ref<boolean>(false)
const detailRow = ref<ContributionItem | null>(null)

/** 审核弹窗 */
const auditVisible = ref<boolean>(false)
const auditRow = ref<ContributionItem | null>(null)
const auditSubmitting = ref<boolean>(false)
const auditFormRef = ref<FormInstance>()

/** 审核表单 */
const auditForm = reactive<{
  auditStatus: AuditResult
  auditRemark: string
  createArticle: boolean
  categoryId: string
}>({
  auditStatus: 1,
  auditRemark: '',
  createArticle: false,
  categoryId: ''
})

/** 状态文案 */
const STATUS_TEXT: Record<AuditStatus, string> = {
  0: '待审核',
  1: '已通过',
  2: '已驳回'
}

/** 状态标签颜色 */
const STATUS_TAG: Record<AuditStatus, 'warning' | 'success' | 'danger'> = {
  0: 'warning',
  1: 'success',
  2: 'danger'
}

/** 弹窗标题 */
const auditTitle = computed<string>(() => (auditForm.auditStatus === 1 ? '通过投稿' : '驳回投稿'))

/** 是否可删除 */
const canDelete = computed<boolean>(() => userStore.can('admin:contribution:delete'))

/** 审核表单校验：驳回必填原因；通过并转文章时必选栏目 */
const auditRules = computed<FormRules<{
  auditStatus: AuditResult
  auditRemark: string
  createArticle: boolean
  categoryId: string
}>>(() => {
  const remarkRules =
    auditForm.auditStatus === 2
      ? [
          { required: true, message: '请填写驳回原因', trigger: 'blur' as const },
          { max: 255, message: '驳回原因不能超过 255 个字符', trigger: 'blur' as const }
        ]
      : [{ max: 255, message: '审核备注不能超过 255 个字符', trigger: 'blur' as const }]
  const categoryRules =
    auditForm.auditStatus === 1 && auditForm.createArticle
      ? [{ required: true, message: '请选择转成文章使用的栏目', trigger: 'change' as const }]
      : []
  return {
    auditRemark: remarkRules,
    categoryId: categoryRules
  }
})

/**
 * 状态文案。
 *
 * @param status 审核状态
 */
function statusText(status: AuditStatus): string {
  return STATUS_TEXT[status]
}

/**
 * 标签类型。
 *
 * @param status 审核状态
 */
function statusTag(status: AuditStatus): 'warning' | 'success' | 'danger' {
  return STATUS_TAG[status]
}

/** 组装查询参数 */
function buildQuery(): ContributionQuery {
  const params: ContributionQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.auditStatus === 0 || query.auditStatus === 1 || query.auditStatus === 2) {
    params.auditStatus = query.auditStatus
  }
  return params
}

/** 加载投稿分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getContributionPageApi(buildQuery())
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

/** 加载栏目下拉 */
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
  query.auditStatus = undefined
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

/**
 * 查看详情。
 *
 * @param row 当前投稿
 */
function openDetail(row: ContributionItem): void {
  detailRow.value = row
  detailVisible.value = true
}

/**
 * 打开审核弹窗。
 *
 * @param row    当前投稿
 * @param result 1-通过 2-驳回
 */
function openAudit(row: ContributionItem, result: AuditResult): void {
  auditRow.value = row
  auditForm.auditStatus = result
  auditForm.auditRemark = result === 1 ? '审核通过' : ''
  auditForm.createArticle = false
  auditForm.categoryId = ''
  auditVisible.value = true
}

/** 提交审核 */
async function submitAudit(): Promise<void> {
  if (!auditFormRef.value || !auditRow.value) {
    return
  }
  const valid = await auditFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  auditSubmitting.value = true
  try {
    await auditContributionApi(auditRow.value.id, {
      auditStatus: auditForm.auditStatus,
      auditRemark: auditForm.auditRemark.trim() || (auditForm.auditStatus === 1 ? '审核通过' : ''),
      createArticle: auditForm.auditStatus === 1 && auditForm.createArticle,
      categoryId:
        auditForm.auditStatus === 1 && auditForm.createArticle ? auditForm.categoryId : undefined
    })
    ElMessage.success(auditForm.auditStatus === 1 ? '审核通过' : '已驳回')
    auditVisible.value = false
    await loadList()
  } finally {
    auditSubmitting.value = false
  }
}

/**
 * 删除投稿。
 *
 * @param row 当前投稿
 */
async function removeContribution(row: ContributionItem): Promise<void> {
  const confirmed = await confirmAction(`确定删除投稿「${row.title}」吗？删除后不可恢复。`)
  if (!confirmed) {
    return
  }
  await deleteContributionApi(row.id)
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
        placeholder="按标题或正文搜索"
        clearable
        style="width: 240px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.auditStatus" placeholder="全部状态" clearable style="width: 150px">
        <el-option label="待审核" :value="0" />
        <el-option label="已通过" :value="1" />
        <el-option label="已驳回" :value="2" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column prop="title" label="投稿标题" min-width="180" show-overflow-tooltip />
      <el-table-column prop="nickname" label="投稿人" width="110">
        <template #default="{ row }">
          <span>{{ row.nickname || '匿名校友' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="投稿正文" min-width="200" show-overflow-tooltip />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.auditStatus)">{{ statusText(row.auditStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170">
        <template #default="{ row }">
          <span>{{ formatDateTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <template v-if="row.auditStatus === 0">
            <el-button link type="success" @click="openAudit(row, 1)">通过</el-button>
            <el-button link type="danger" @click="openAudit(row, 2)">驳回</el-button>
          </template>
          <el-button v-if="canDelete" link type="danger" @click="removeContribution(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无投稿数据" />
      </template>
    </el-table>

    <el-dialog v-model="detailVisible" title="投稿详情" width="640px">
      <el-descriptions v-if="detailRow" :column="1" border>
        <el-descriptions-item label="投稿标题">{{ detailRow.title }}</el-descriptions-item>
        <el-descriptions-item label="投稿人">{{ detailRow.nickname || '匿名校友' }}</el-descriptions-item>
        <el-descriptions-item label="联系方式">{{ detailRow.contact || '—' }}</el-descriptions-item>
        <el-descriptions-item label="投稿正文">
          <span class="contribution-dialog__text">{{ detailRow.content }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="附件图片">
          <el-image
            v-if="detailRow.attachUrl"
            :src="detailRow.attachUrl"
            fit="cover"
            style="width: 120px; height: 80px; border-radius: 4px"
            :preview-src-list="[detailRow.attachUrl]"
            preview-teleported
          />
          <span v-else>—</span>
        </el-descriptions-item>
        <el-descriptions-item label="审核状态">
          <el-tag :type="statusTag(detailRow.auditStatus)">{{ statusText(detailRow.auditStatus) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="审核备注">{{ detailRow.auditRemark || '—' }}</el-descriptions-item>
        <el-descriptions-item label="转为文章">
          <span>{{ detailRow.articleId ? `已转文章 ID：${detailRow.articleId}` : '未转文章' }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ formatDateTime(detailRow.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ formatDateTime(detailRow.auditTime) }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="auditVisible" :title="auditTitle" width="560px" :close-on-click-modal="false">
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="110px">
        <el-form-item label="投稿标题">
          <span class="contribution-dialog__text">{{ auditRow?.title }}</span>
        </el-form-item>
        <template v-if="auditForm.auditStatus === 1">
          <el-form-item label="转为文章草稿">
            <el-switch v-model="auditForm.createArticle" />
            <span class="contribution-dialog__hint">开启后按所选栏目生成一篇草稿文章</span>
          </el-form-item>
          <el-form-item v-if="auditForm.createArticle" label="文章栏目" prop="categoryId">
            <el-select v-model="auditForm.categoryId" placeholder="请选择栏目" style="width: 240px">
              <el-option v-for="item in categoryOptions" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item :label="auditForm.auditStatus === 2 ? '驳回原因' : '审核备注'" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            :placeholder="auditForm.auditStatus === 2 ? '请填写驳回原因，将同步展示给投稿人' : '可填写审核备注'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button
          :type="auditForm.auditStatus === 1 ? 'primary' : 'danger'"
          :loading="auditSubmitting"
          @click="submitAudit"
        >
          {{ auditForm.auditStatus === 1 ? '确认通过' : '确认驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </TablePage>
</template>

<style scoped>
.contribution-dialog__text {
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
}

.contribution-dialog__hint {
  margin-left: 12px;
  color: #9a9a9a;
  font-size: 12px;
}
</style>
