<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import { auditMessageApi, deleteMessageApi, getMessagePageApi } from '@/api/admin/audit'
import type { AuditResult, AuditStatus, MessageItem, MessageQuery } from '@/types/audit'
import { useUserStore } from '@/stores/user'
import { confirmAction } from '@/utils/confirm'
import { formatDateTime } from '@/utils/format'

/**
 * 留言审核。
 *
 * <p>接口：GET /api/admin/messages（分页 + 状态筛选）、PUT /api/admin/messages/{id}/audit、
 * DELETE /api/admin/messages/{id}。驳回必须填写原因；删除按钮按权限码
 * admin:message:delete 控制（内容管理员默认没有该权限）。</p>
 */
const userStore = useUserStore()

const loading = ref<boolean>(false)
const list = ref<MessageItem[]>([])
const total = ref<number>(0)

/** 查询条件（含分页） */
const query = reactive<MessageQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  auditStatus: undefined
})

/** 详情弹窗 */
const detailVisible = ref<boolean>(false)
const detailRow = ref<MessageItem | null>(null)

/** 审核弹窗（仅驳回需要填写原因） */
const auditVisible = ref<boolean>(false)
const auditRow = ref<MessageItem | null>(null)
const auditSubmitting = ref<boolean>(false)
const auditFormRef = ref<FormInstance>()

/** 驳回表单 */
const auditForm = reactive<{ auditStatus: AuditResult; auditRemark: string }>({
  auditStatus: 2,
  auditRemark: ''
})

/** 驳回原因校验：必填且不超过 255 字 */
const auditRules: FormRules<{ auditStatus: AuditResult; auditRemark: string }> = {
  auditRemark: [
    { required: true, message: '请填写驳回原因', trigger: 'blur' },
    { max: 255, message: '驳回原因不能超过 255 个字符', trigger: 'blur' }
  ]
}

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

/** 是否可删除（按权限码控制） */
const canDelete = computed<boolean>(() => userStore.can('admin:message:delete'))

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
function buildQuery(): MessageQuery {
  const params: MessageQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.auditStatus === 0 || query.auditStatus === 1 || query.auditStatus === 2) {
    params.auditStatus = query.auditStatus
  }
  return params
}

/** 加载留言分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getMessagePageApi(buildQuery())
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
 * @param row 当前留言
 */
function openDetail(row: MessageItem): void {
  detailRow.value = row
  detailVisible.value = true
}

/**
 * 通过留言：二次确认后直接提交。
 *
 * @param row 当前留言
 */
async function approve(row: MessageItem): Promise<void> {
  const confirmed = await confirmAction('确定通过该条留言吗？通过后前台立即展示。')
  if (!confirmed) {
    return
  }
  await auditMessageApi(row.id, { auditStatus: 1, auditRemark: '审核通过' })
  ElMessage.success('审核通过')
  await loadList()
}

/**
 * 打开驳回弹窗。
 *
 * @param row 当前留言
 */
function openReject(row: MessageItem): void {
  auditRow.value = row
  auditForm.auditStatus = 2
  auditForm.auditRemark = ''
  auditVisible.value = true
}

/** 提交驳回 */
async function submitReject(): Promise<void> {
  if (!auditFormRef.value || !auditRow.value) {
    return
  }
  const valid = await auditFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  auditSubmitting.value = true
  try {
    await auditMessageApi(auditRow.value.id, {
      auditStatus: auditForm.auditStatus,
      auditRemark: auditForm.auditRemark.trim()
    })
    ElMessage.success('已驳回')
    auditVisible.value = false
    await loadList()
  } finally {
    auditSubmitting.value = false
  }
}

/**
 * 删除留言。
 *
 * @param row 当前留言
 */
async function removeMessage(row: MessageItem): Promise<void> {
  const confirmed = await confirmAction('确定删除该条留言吗？删除后不可恢复。')
  if (!confirmed) {
    return
  }
  await deleteMessageApi(row.id)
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
        placeholder="按留言内容搜索"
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
      <el-table-column prop="nickname" label="留言人" width="120">
        <template #default="{ row }">
          <span>{{ row.nickname || '匿名用户' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="content" label="留言内容" min-width="240" show-overflow-tooltip />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.auditStatus)">{{ statusText(row.auditStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="auditRemark" label="审核备注" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.auditRemark || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="提交时间" width="170">
        <template #default="{ row }">
          <span>{{ formatDateTime(row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="210" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <template v-if="row.auditStatus === 0">
            <el-button link type="success" @click="approve(row)">通过</el-button>
            <el-button link type="danger" @click="openReject(row)">驳回</el-button>
          </template>
          <el-button v-if="canDelete" link type="danger" @click="removeMessage(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无留言数据" />
      </template>
    </el-table>

    <el-dialog v-model="detailVisible" title="留言详情" width="560px">
      <el-descriptions v-if="detailRow" :column="1" border>
        <el-descriptions-item label="留言人">{{ detailRow.nickname || '匿名用户' }}</el-descriptions-item>
        <el-descriptions-item label="留言内容">{{ detailRow.content }}</el-descriptions-item>
        <el-descriptions-item label="审核状态">
          <el-tag :type="statusTag(detailRow.auditStatus)">{{ statusText(detailRow.auditStatus) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="审核备注">{{ detailRow.auditRemark || '—' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ formatDateTime(detailRow.createTime) }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ formatDateTime(detailRow.auditTime) }}</el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="auditVisible" title="驳回留言" width="520px" :close-on-click-modal="false">
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="90px">
        <el-form-item label="留言内容">
          <span class="audit-dialog__content">{{ auditRow?.content }}</span>
        </el-form-item>
        <el-form-item label="驳回原因" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请填写驳回原因，将同步展示给留言用户"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="danger" :loading="auditSubmitting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </TablePage>
</template>

<style scoped>
.audit-dialog__content {
  color: var(--color-text-secondary);
  font-size: 13px;
  line-height: 1.6;
}
</style>
