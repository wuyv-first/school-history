<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { registerApi } from '@/api/auth'
import { useUserStore } from '@/stores/user'

/**
 * 注册页。
 *
 * <p>注册成功后自动以刚填写的账号登录并回到首页；若自动登录失败（如网络异常），
 * 仍跳转登录页让用户手动登录，不阻塞注册结果。</p>
 */
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const submitting = ref<boolean>(false)

const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: ''
})

/**
 * 校验确认密码是否与密码一致。
 */
function validateConfirm(_rule: unknown, value: string, callback: (error?: Error) => void): void {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

/** 表单校验规则，与后端 RegisterDTO 校验保持一致 */
const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_]{4,20}$/,
      message: '用户名为 4-20 位字母、数字或下划线',
      trigger: 'blur'
    }
  ],
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { max: 50, message: '昵称长度不能超过 50', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度为 6-32 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' },
    { max: 100, message: '邮箱长度不能超过 100', trigger: 'blur' }
  ],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

/** 提交注册 */
async function handleSubmit(): Promise<void> {
  if (!formRef.value || submitting.value) {
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) {
    return
  }
  submitting.value = true
  const account = form.username.trim()
  const password = form.password
  try {
    await registerApi({
      username: account,
      password,
      nickname: form.nickname.trim(),
      email: form.email.trim() || undefined,
      phone: form.phone.trim() || undefined
    })
    ElMessage.success('注册成功，正在为你登录')
    try {
      await userStore.login({ username: account, password })
      await router.replace({ name: 'Home' })
    } catch {
      await router.replace({ name: 'Login' })
    }
  } catch {
    // 用户名重复等错误提示由请求拦截器统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="register-page">
    <div class="register-card">
      <header class="register-card__header">
        <span class="register-card__mark">史</span>
        <div>
          <h1 class="register-card__title">注册校友账号</h1>
          <p class="register-card__subtitle">School History Museum</p>
        </div>
      </header>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @keyup.enter="handleSubmit"
      >
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="4-20 位字母、数字或下划线" clearable />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="展示在留言与投稿中的名称" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-32 位密码" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            show-password
            placeholder="再次输入密码"
          />
        </el-form-item>
        <el-form-item label="邮箱（选填）" prop="email">
          <el-input v-model="form.email" placeholder="alumni@school.edu.cn" clearable />
        </el-form-item>
        <el-form-item label="手机号（选填）" prop="phone">
          <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" clearable />
        </el-form-item>
        <el-form-item>
          <el-button class="register-card__submit" type="primary" :loading="submitting" @click="handleSubmit">
            注册并登录
          </el-button>
        </el-form-item>
      </el-form>

      <footer class="register-card__footer">
        <span>已有账号？</span>
        <router-link class="register-card__link" to="/login">去登录</router-link>
        <router-link class="register-card__link" to="/">返回首页</router-link>
      </footer>
    </div>
  </div>
</template>

<style scoped>
.register-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px;
  background: linear-gradient(160deg, #2b2118 0%, #4a2f22 45%, #8c1c13 100%);
}

.register-card {
  width: 460px;
  padding: 32px 32px 20px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 18px 40px rgba(0, 0, 0, 0.28);
}

.register-card__header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 24px;
}

.register-card__mark {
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

.register-card__title {
  margin: 0;
  font-size: 20px;
  letter-spacing: 1px;
  color: #2f2f2f;
}

.register-card__subtitle {
  margin: 2px 0 0;
  color: #9a9a9a;
  font-size: 12px;
  letter-spacing: 1px;
}

.register-card :deep(.el-form-item__label) {
  color: #555;
  font-size: 13px;
}

.register-card__submit {
  width: 100%;
  height: 42px;
  font-size: 15px;
  letter-spacing: 2px;
  background: #8c1c13;
  border-color: #8c1c13;
}

.register-card__submit:hover,
.register-card__submit:focus {
  background: #a52a1f;
  border-color: #a52a1f;
}

.register-card__footer {
  display: flex;
  justify-content: center;
  gap: 12px;
  padding-top: 12px;
  color: #9a9a9a;
  font-size: 13px;
}

.register-card__link {
  color: #8c1c13;
  text-decoration: none;
}
</style>
