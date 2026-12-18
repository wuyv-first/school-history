<script setup lang="ts">
import { useRouter } from 'vue-router'

/** 403：已登录但角色不足，由路由守卫在角色校验失败时跳转。 */
const router = useRouter()

function goHome(): void {
  void router.push({ name: 'Home' })
}
</script>

<template>
  <div class="error-page">
    <el-result icon="warning" title="403" sub-title="没有访问该页面的权限，请联系管理员分配角色">
      <template #extra>
        <el-button type="primary" @click="goHome">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<style scoped>
.error-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  background: #f7f5f1;
}
</style>
