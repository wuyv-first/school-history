<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import type { LoginForm } from '@/types/user'

/**
 * 登录页。
 *
 * <p>对接 `POST /api/public/auth/login`，成功后按角色跳转：
 * 后台角色进 /admin/dashboard，普通用户回前台首页；若来自守卫重定向则优先回原页面。
 * 登录失败的错误提示由 Axios 响应拦截器统一弹出，这里只负责按钮 loading 状态。</p>
 */
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()

const form = reactive<LoginForm>({
  username: '',
  password: ''
})

const submitting = ref(false)

/** 表单校验规则：必填 + 用户名格式 + 密码长度 */
const rules: FormRules<LoginForm> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,20}$/, message: '用户名为 3-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' }
  ]
}

/**
 * 解析登录后的跳转目标：优先回跳原页面，其次按角色分流。
 */
function resolveRedirect(): string {
  const redirect = route.query.redirect
  if (typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')) {
    return redirect
  }
  return userStore.isAdmin ? '/admin/dashboard' : '/'
}

/**
 * 提交登录。
 */
async function handleSubmit(): Promise<void> {
  if (!formRef.value || submitting.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }

  submitting.value = true
  try {
    await userStore.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('登录成功')
    await router.replace(resolveRedirect())
  } catch {
    // 失败提示由请求拦截器统一处理，此处只收尾 loading
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <header class="login-card__header">
        <span class="login-card__mark">史</span>
        <div>
          <h1 class="login-card__title">校史馆后台管理</h1>
          <p class="login-card__subtitle">School History Museum</p>
        </div>
      </header>

      <el-form
        ref="formRef"
        class="login-card__form"
        :model="form"
        :rules="rules"
        label-position="top"
        @keyup.enter="handleSubmit"
      >
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" clearable autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
            autocomplete="current-password"
          />
        </el-form-item>
        <el-form-item>
          <el-button class="login-card__submit" type="primary" :loading="submitting" @click="handleSubmit">
            登录
          </el-button>
        </el-form-item>
      </el-form>

      <footer class="login-card__footer">
        <router-link class="login-card__link" to="/">返回前台首页</router-link>
      </footer>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px;
  background: linear-gradient(160deg, #2b2118 0%, #4a2f22 45%, #8c1c13 100%);
}

.login-card {
  width: 420px;
  padding: 32px 32px 20px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 18px 40px rgba(0, 0, 0, 0.28);
}

.login-card__header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 28px;
}

.login-card__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 10px;
  background: #8c1c13;
  color: #fff;
  font-size: 22px;
  font-weight: 700;
}

.login-card__title {
  margin: 0;
  font-size: 20px;
  letter-spacing: 1px;
  color: #2f2f2f;
}

.login-card__subtitle {
  margin: 2px 0 0;
  color: #9a9a9a;
  font-size: 12px;
  letter-spacing: 1px;
}

.login-card__form :deep(.el-form-item__label) {
  color: #555;
  font-size: 13px;
}

.login-card__submit {
  width: 100%;
  height: 42px;
  font-size: 15px;
  letter-spacing: 4px;
  background: #8c1c13;
  border-color: #8c1c13;
}

.login-card__submit:hover,
.login-card__submit:focus {
  background: #a52a1f;
  border-color: #a52a1f;
}

.login-card__footer {
  display: flex;
  justify-content: center;
  padding-top: 12px;
}

.login-card__link {
  color: #8c1c13;
  font-size: 13px;
  text-decoration: none;
}
</style>
