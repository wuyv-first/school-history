<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { getSiteConfigApi, updateSiteConfigApi } from '@/api/admin/system'
import type { SiteConfig, SiteConfigKey } from '@/types/system'

/**
 * 系统配置。
 *
 * <p>接口：GET/PUT /api/admin/config（仅超级管理员）。
 * 配置项以键值对保存到 sys_config，保存后前台公开配置接口同步返回最新值。</p>
 */
const CONFIG_KEYS: SiteConfigKey[] = [
  'siteName',
  'siteIntro',
  'contactPhone',
  'contactEmail',
  'address',
  'icpNumber'
]

const loading = ref<boolean>(false)
const submitting = ref<boolean>(false)
const formRef = ref<FormInstance>()

/** 配置表单 */
const form = reactive<SiteConfig>({
  siteName: '',
  siteIntro: '',
  contactPhone: '',
  contactEmail: '',
  address: '',
  icpNumber: ''
})

/** 表单校验规则 */
const rules: FormRules<SiteConfig> = {
  siteName: [
    { required: true, message: '请输入站点名称', trigger: 'blur' },
    { max: 100, message: '站点名称不能超过 100 个字符', trigger: 'blur' }
  ],
  siteIntro: [{ max: 200, message: '站点简介不能超过 200 个字符', trigger: 'blur' }],
  contactPhone: [{ max: 50, message: '联系电话不能超过 50 个字符', trigger: 'blur' }],
  contactEmail: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  address: [{ max: 200, message: '校址不能超过 200 个字符', trigger: 'blur' }],
  icpNumber: [{ max: 100, message: '备案号不能超过 100 个字符', trigger: 'blur' }]
}

/** 加载配置 */
async function loadConfig(): Promise<void> {
  loading.value = true
  try {
    const config = await getSiteConfigApi()
    CONFIG_KEYS.forEach((key) => {
      form[key] = config[key] ?? ''
    })
  } finally {
    loading.value = false
  }
}

/** 保存配置 */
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
    await updateSiteConfigApi({ ...form })
    ElMessage.success('保存成功，前台站点信息已同步更新')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void loadConfig()
})
</script>

<template>
  <section v-loading="loading" class="config-page">
    <header class="config-page__header">
      <h2 class="config-page__title">系统配置</h2>
      <p class="config-page__desc">
        维护站点基础信息，保存后前台页头、页脚与浏览器标题同步生效。
      </p>
    </header>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="config-page__form">
      <el-form-item label="站点名称" prop="siteName">
        <el-input v-model="form.siteName" maxlength="100" show-word-limit placeholder="请输入站点名称" />
      </el-form-item>
      <el-form-item label="站点简介" prop="siteIntro">
        <el-input
          v-model="form.siteIntro"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="用于首页与页脚的站点简介"
        />
      </el-form-item>
      <el-form-item label="联系电话" prop="contactPhone">
        <el-input v-model="form.contactPhone" maxlength="50" placeholder="请输入联系电话" />
      </el-form-item>
      <el-form-item label="联系邮箱" prop="contactEmail">
        <el-input v-model="form.contactEmail" maxlength="100" placeholder="请输入联系邮箱" />
      </el-form-item>
      <el-form-item label="校址" prop="address">
        <el-input v-model="form.address" maxlength="200" placeholder="请输入校址" />
      </el-form-item>
      <el-form-item label="备案号" prop="icpNumber">
        <el-input v-model="form.icpNumber" maxlength="100" placeholder="请输入备案号" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存配置</el-button>
        <el-button @click="loadConfig">还原</el-button>
      </el-form-item>
    </el-form>
  </section>
</template>

<style scoped>
.config-page {
  padding: 24px;
  background: #fff;
  border-radius: 10px;
}

.config-page__header {
  margin-bottom: 20px;
}

.config-page__title {
  margin: 0 0 8px;
  font-size: 18px;
}

.config-page__desc {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.config-page__form {
  max-width: 640px;
}
</style>
