<script setup lang="ts">
import { useRouter } from 'vue-router'

/** 404：路由未命中，由通配路由承接。 */
const router = useRouter()

function goHome(): void {
  void router.push({ name: 'Home' })
}
</script>

<template>
  <div class="error-page">
    <el-result icon="info" title="404" sub-title="页面不存在或已被移除">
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
