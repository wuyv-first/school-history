<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import TablePage from '@/components/admin/TablePage.vue'
import {
  assignUserRolesApi,
  createUserApi,
  deleteUserApi,
  getRoleOptionsApi,
  getUserPageApi,
  resetUserPasswordApi,
  updateUserApi,
  updateUserStatusApi
} from '@/api/admin/system'
import type { AdminUserItem, AdminUserPayload, AdminUserQuery, RoleItem } from '@/types/system'
import { useUserStore } from '@/stores/user'
import { confirmAction } from '@/utils/confirm'
import { formatDateTime } from '@/utils/format'

/**
 * 用户管理。
 *
 * <p>接口：GET/POST /api/admin/users、PUT/DELETE /api/admin/users/{id}、
 * PUT /api/admin/users/{id}/status|password|roles；角色下拉复用 /api/admin/roles/options。
 * 仅超级管理员可见（菜单与路由双重限制）。</p>
 */
const userStore = useUserStore()

const loading = ref<boolean>(false)
const list = ref<AdminUserItem[]>([])
const total = ref<number>(0)
const roleOptions = ref<RoleItem[]>([])

/** 查询条件（含分页） */
const query = reactive<AdminUserQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: undefined,
  roleCode: ''
})

const dialogVisible = ref<boolean>(false)
const editingId = ref<string>('')
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 用户表单模型 */
const form = reactive<AdminUserPayload>({
  username: '',
  password: '',
  nickname: '',
  email: '',
  phone: '',
  avatar: '',
  status: 1,
  roleIds: []
})

/** 重置密码弹窗 */
const passwordVisible = ref<boolean>(false)
const passwordRow = ref<AdminUserItem | null>(null)
const passwordSubmitting = ref<boolean>(false)
const passwordFormRef = ref<FormInstance>()
const passwordForm = reactive<{ newPassword: string }>({ newPassword: '' })

/** 用户表单校验：新增时校验用户名与密码，编辑时不校验 */
const formRules = computed<FormRules<AdminUserPayload>>(() => {
  const usernameRules = editingId.value
    ? []
    : [
        { required: true, message: '请输入用户名', trigger: 'blur' as const },
        {
          pattern: /^[A-Za-z0-9_]{4,20}$/,
          message: '用户名只能为 4-20 位字母、数字或下划线',
          trigger: 'blur' as const
        }
      ]
  const passwordRules = editingId.value
    ? []
    : [
        { required: true, message: '请输入初始密码', trigger: 'blur' as const },
        { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' as const }
      ]
  return {
    username: usernameRules,
    password: passwordRules,
    nickname: [
      { required: true, message: '请输入昵称', trigger: 'blur' },
      { max: 50, message: '昵称不能超过 50 个字符', trigger: 'blur' }
    ],
    email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
    phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
    status: [{ required: true, message: '请选择状态', trigger: 'change' }],
    roleIds: [{ required: true, message: '请至少选择一个角色', trigger: 'change' }]
  }
})

/** 重置密码校验 */
const passwordRules: FormRules<{ newPassword: string }> = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' }
  ]
}

/** 组装查询参数 */
function buildQuery(): AdminUserQuery {
  const params: AdminUserQuery = { pageNum: query.pageNum, pageSize: query.pageSize }
  const keyword = query.keyword?.trim() ?? ''
  if (keyword) {
    params.keyword = keyword
  }
  if (query.status === 0 || query.status === 1) {
    params.status = query.status
  }
  if (query.roleCode) {
    params.roleCode = query.roleCode
  }
  return params
}

/** 加载用户分页列表 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const result = await getUserPageApi(buildQuery())
    list.value = result.records
    total.value = result.total
  } finally {
    loading.value = false
  }
}

/** 加载角色下拉 */
async function loadRoles(): Promise<void> {
  roleOptions.value = await getRoleOptionsApi()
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
  query.roleCode = ''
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
    username: '',
    password: '',
    nickname: '',
    email: '',
    phone: '',
    avatar: '',
    status: 1,
    roleIds: []
  })
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗。
 *
 * @param row 当前用户
 */
function openEdit(row: AdminUserItem): void {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username,
    password: '',
    nickname: row.nickname,
    email: row.email ?? '',
    phone: row.phone ?? '',
    avatar: '',
    status: row.status,
    roleIds: [...row.roleIds]
  })
  dialogVisible.value = true
}

/** 提交用户表单 */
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
      const payload: AdminUserPayload = {
        nickname: form.nickname,
        email: form.email,
        phone: form.phone,
        avatar: form.avatar,
        status: form.status,
        roleIds: form.roleIds
      }
      await updateUserApi(editingId.value, payload)
      await assignUserRolesApi(editingId.value, form.roleIds)
      ElMessage.success('修改成功')
    } else {
      await createUserApi({ ...form, roleIds: [...form.roleIds] })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await loadList()
  } finally {
    submitting.value = false
  }
}

/**
 * 启用 / 禁用用户。
 *
 * @param row 当前用户
 */
async function toggleStatus(row: AdminUserItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1
  if (target === 0) {
    const confirmed = await confirmAction(`确定禁用账号「${row.username}」吗？禁用后该账号无法登录。`)
    if (!confirmed) {
      return
    }
  }
  try {
    await updateUserStatusApi(row.id, target)
    row.status = target
    ElMessage.success(target === 1 ? '已启用' : '已禁用')
  } catch {
    // 失败保持原状态
  }
}

/**
 * 打开重置密码弹窗。
 *
 * @param row 当前用户
 */
function openResetPassword(row: AdminUserItem): void {
  passwordRow.value = row
  passwordForm.newPassword = ''
  passwordVisible.value = true
}

/** 提交重置密码 */
async function submitResetPassword(): Promise<void> {
  if (!passwordFormRef.value || !passwordRow.value) {
    return
  }
  const valid = await passwordFormRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  passwordSubmitting.value = true
  try {
    await resetUserPasswordApi(passwordRow.value.id, passwordForm.newPassword)
    ElMessage.success('密码重置成功')
    passwordVisible.value = false
  } finally {
    passwordSubmitting.value = false
  }
}

/**
 * 删除用户。
 *
 * @param row 当前用户
 */
async function removeUser(row: AdminUserItem): Promise<void> {
  if (row.id === userStore.userInfo?.id) {
    ElMessage.warning('不能删除当前登录账号')
    return
  }
  const confirmed = await confirmAction(`确定删除用户「${row.username}」吗？删除后不可恢复。`)
  if (!confirmed) {
    return
  }
  await deleteUserApi(row.id)
  ElMessage.success('删除成功')
  await loadList()
}

onMounted(() => {
  void loadRoles()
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
        placeholder="按用户名或昵称搜索"
        clearable
        style="width: 220px"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="query.roleCode" placeholder="全部角色" clearable style="width: 160px">
        <el-option label="超级管理员" value="SUPER_ADMIN" />
        <el-option label="内容管理员" value="CONTENT_ADMIN" />
        <el-option label="普通用户" value="USER" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
        <el-option label="正常" :value="1" />
        <el-option label="禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="handleReset">重置</el-button>
    </template>

    <template #actions>
      <el-button type="primary" @click="openCreate">新增用户</el-button>
    </template>

    <el-table :data="list" stripe border>
      <el-table-column prop="username" label="用户名" width="120" />
      <el-table-column prop="nickname" label="昵称" width="110" />
      <el-table-column label="角色" min-width="150">
        <template #default="{ row }">
          <el-tag v-for="name in row.roleNames" :key="name" class="user-table__role" type="info">
            {{ name }}
          </el-tag>
          <span v-if="row.roleNames.length === 0">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="email" label="邮箱" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          <span>{{ row.email || '—' }}</span>
        </template>
      </el-table-column>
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
      <el-table-column prop="lastLoginTime" label="最后登录" width="160">
        <template #default="{ row }">
          <span>{{ formatDateTime(row.lastLoginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="warning" @click="openResetPassword(row)">重置密码</el-button>
          <el-button link type="danger" @click="removeUser(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无用户数据" />
      </template>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑用户' : '新增用户'"
      width="620px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="90px">
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            :disabled="Boolean(editingId)"
            maxlength="20"
            placeholder="4-20 位字母、数字或下划线"
          />
        </el-form-item>
        <el-form-item v-if="!editingId" label="初始密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            maxlength="32"
            placeholder="6-32 位密码"
          />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" maxlength="50" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" maxlength="100" placeholder="选填" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" maxlength="11" placeholder="选填，11 位手机号" />
        </el-form-item>
        <el-form-item label="角色" prop="roleIds">
          <el-select v-model="form.roleIds" multiple placeholder="请选择角色" style="width: 100%">
            <el-option
              v-for="role in roleOptions"
              :key="role.id"
              :label="role.roleName"
              :value="role.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="passwordVisible" title="重置密码" width="480px" :close-on-click-modal="false">
      <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="90px">
        <el-form-item label="账号">
          <span>{{ passwordRow?.username }}</span>
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            show-password
            maxlength="32"
            placeholder="6-32 位新密码"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSubmitting" @click="submitResetPassword">
          确认重置
        </el-button>
      </template>
    </el-dialog>
  </TablePage>
</template>

<style scoped>
.user-table__role {
  margin-right: 4px;
}
</style>
