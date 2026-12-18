<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules, TreeInstance } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import {
  assignRolePermissionsApi,
  createRoleApi,
  deleteRoleApi,
  getPermissionTreeApi,
  getRolePageApi,
  updateRoleApi,
  updateRoleStatusApi
} from '@/api/admin/system'
import type { PermissionNode, RoleItem, RolePayload, RoleQuery } from '@/types/system'
import { confirmAction } from '@/utils/confirm'

/**
 * 角色管理。
 *
 * <p>接口：GET/POST /api/admin/roles、PUT/DELETE /api/admin/roles/{id}、
 * PUT /api/admin/roles/{id}/status|permissions；权限树来自 /api/admin/permissions/tree。
 * 超级管理员角色受保护：不可删除、不可禁用、权限不可修改。</p>
 */
const SUPER_ADMIN_CODE = 'SUPER_ADMIN'

const loading = ref<boolean>(false)
const list = ref<RoleItem[]>([])
const total = ref<number>(0)
const permissionTree = ref<PermissionNode[]>([])

/** 查询条件（含分页） */
const query = reactive<RoleQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: undefined
})

const dialogVisible = ref<boolean>(false)
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 角色表单模型 */
const form = reactive<RolePayload>({
  roleCode: '',
  roleName: '',
  description: '',
  sort: 0,
  status: 1
})

/** 权限分配弹窗 */
const permissionVisible = ref<boolean>(false)
const permissionRow = ref<RoleItem | null>(null)
const permissionSubmitting = ref<boolean>(false)
const treeRef = ref<TreeInstance>()

/** 权限树配置 */
const treeProps = { label: 'permName', children: 'children' }

/** 角色表单校验规则 */
const rules: FormRules<RolePayload> = {
  roleCode: [
    { required: true, message: '请输入角色编码', trigger: 'blur' },
    {
      pattern: /^[A-Z][A-Z0-9_]{1,49}$/,
      message: '角色编码只能为大写字母、数字或下划线，且以字母开头',
      trigger: 'blur'
    }
  ],
  roleName: [
    { required: true, message: '请输入角色名称', trigger: 'blur' },
    { max: 50, message: '角色名称不能超过 50 个字符', trigger: 'blur' }
  ],
  description: [{ max: 255, message: '角色描述不能超过 255 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

/** 当前权限弹窗对应的角色是否为超级管理员 */
const isSuperAdminRole = computed<boolean>(() => permissionRow.value?.roleCode === SUPER_ADMIN_CODE)

/** 组装查询参数 */
function buildQuery(): RoleQuery {
  const params: RoleQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  return params
}

/** 加载角色分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getRolePageApi(buildQuery())
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

/** 加载权限树 */
async function loadPermissionTree(): Promise<void> {
  permissionTree.value = await getPermissionTreeApi()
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
  Object.assign(form, { roleCode: '', roleName: '', description: '', sort: 0, status: 1 })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前角色
 */
function openEdit(row: RoleItem): void {
  editingId.value = row.id
  Object.assign(form, {
    roleCode: row.roleCode,
    roleName: row.roleName,
    description: row.description ?? '',
    sort: row.sort,
    status: row.status
  })
  dialogVisible.value = true
}

/** 提交角色表单 */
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
      await updateRoleApi(editingId.value, { ...form })
      ElMessage.success('修改成功')
    } else {
      await createRoleApi({ ...form })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 启用 / 禁用角色。
 *
 * @param row 当前角色
 */
async function toggleStatus(row: RoleItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  if (target === 0) {
    const confirmed = await confirmAction(`确定禁用角色「${row.roleName}」吗？禁用后该角色不再参与鉴权。`)
    if (!confirmed) {
      return
    }
  }
  try {
    await updateRoleStatusApi(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已启用' : '已禁用')
  } catch {
    // 失败保持原状态
  }
}

/**
 * 删除角色。
 *
 * @param row 当前角色
 */
async function removeRole(row: RoleItem): Promise<void> {
  if (row.roleCode === SUPER_ADMIN_CODE) {
    ElMessage.warning('超级管理员角色不可删除')
    return
  }
  const confirmed = await confirmAction(
    `确定删除角色「${row.roleName}」吗？角色下存在用户时无法删除。`
  )
  if (!confirmed) {
    return
  }
  await deleteRoleApi(row.id)
  ElMessage.success('删除成功')
  await loadList()
}

/**
 * 打开权限分配弹窗。
 *
 * @param row 当前角色
 */
function openPermission(row: RoleItem): void {
  if (row.roleCode === SUPER_ADMIN_CODE) {
    ElMessage.warning('超级管理员角色权限不可修改')
    return
  }
  permissionRow.value = row
  permissionVisible.value = true
}

/** 权限弹窗渲染完成后回显已分配权限 */
function handlePermissionOpened(): void {
  treeRef.value?.setCheckedKeys(permissionRow.value?.permissionIds ?? [])
}

/** 保存权限分配（含半选中的父级） */
async function submitPermission(): Promise<void> {
  if (!treeRef.value || !permissionRow.value) {
    return
  }
  const checked = treeRef.value.getCheckedKeys(false)
  const halfChecked = treeRef.value.getHalfCheckedKeys()
  const permissionIds = [...checked, ...halfChecked].map((key) => String(key))
  permissionSubmitting.value = true
  try {
    await assignRolePermissionsApi(permissionRow.value.id, permissionIds)
    ElMessage.success('权限分配成功')
    permissionVisible.value = false
    await loadList()
  } finally {
    permissionSubmitting.value = false
  }
}

onMounted(() => {
  void loadPermissionTree()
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
        placeholder="按角色名称或编码搜索"
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="启用" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增角色</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column prop="roleName" label="角色名称" width="130" />
      <el-table-column prop="roleCode" label="角色编码" width="160" />
      <el-table-column prop="description" label="角色描述" min-width="180" show-overflow-tooltip />
      <el-table-column prop="userCount" label="用户数" width="80" align="center">
        <template #default="{ row }">
          <span>{{ row.userCount ?? 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="70" align="center" />
      <el-table-column label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status"
            :active-value="1"
            :inactive-value="0"
            :disabled="row.roleCode === SUPER_ADMIN_CODE"
            @change="toggleStatus(row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button
            link
            type="warning"
            :disabled="row.roleCode === SUPER_ADMIN_CODE"
            @click="openPermission(row)"
          >
            分配权限
          </el-button>
          <el-button
            link
            type="danger"
            :disabled="row.roleCode === SUPER_ADMIN_CODE"
            @click="removeRole(row)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无角色数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑角色' : '新增角色'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="角色编码" prop="roleCode">
          <el-input
            v-model="form.roleCode"
            :disabled="Boolean(editingId)"
            maxlength="50"
            placeholder="如 AUDIT_ADMIN，创建后不可修改"
          />
        </el-form-item>
        <el-form-item label="角色名称" prop="roleName">
          <el-input v-model="form.roleName" maxlength="50" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="请输入角色描述"
          />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="permissionVisible"
      :title="`分配权限 · ${permissionRow?.roleName ?? ''}`"
      width="560px"
      :close-on-click-modal="false"
      @opened="handlePermissionOpened"
    >
      <p class="role-permission__hint">勾选该角色可访问的菜单与操作，保存后该角色用户重新登录即生效。</p>
      <div class="role-permission__tree">
        <el-tree
          ref="treeRef"
          :data="permissionTree"
          :props="treeProps"
          node-key="id"
          show-checkbox
          default-expand-all
        />
      </div>
      <template #footer>
        <el-button @click="permissionVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="permissionSubmitting"
          :disabled="isSuperAdminRole"
          @click="submitPermission"
        >
          保存权限
        </el-button>
      </template>
    </el-dialog>
  </TablePage>
</template>

<style scoped>
.role-permission__hint {
  margin: 0 0 12px;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.role-permission__tree {
  max-height: 420px;
  overflow-y: auto;
  padding: 8px;
  border: 1px solid var(--color-border);
  border-radius: 6px;
}
</style>
