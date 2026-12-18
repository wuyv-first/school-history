<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useMenuStore } from '@/stores/menu'

/**
 * 后台业务页占位。
 *
 * <p>动态菜单里的业务页面由各模块逐步实现，未实现前统一落到本页，
 * 保证菜单可点击、面包屑可读、布局不出现 404。</p>
 */
const route = useRoute()
const menuStore = useMenuStore()

const title = computed<string>(() => {
  const menuTitle = menuStore.titleOf(route.path)
  if (menuTitle) {
    return menuTitle
  }
  return typeof route.meta.title === 'string' ? route.meta.title : '功能页面'
})
</script>

<template>
  <section class="admin-placeholder">
    <h2 class="admin-placeholder__title">{{ title }}</h2>
    <p class="admin-placeholder__desc">该页面将在后续模块中实现，当前仅提供布局与菜单入口。</p>
    <p class="admin-placeholder__path">路由：{{ route.path }}</p>
  </section>
</template>

<style scoped>
.admin-placeholder {
  padding: 32px;
  background: #fff;
  border-radius: 10px;
}

.admin-placeholder__title {
  margin: 0 0 12px;
  font-size: 18px;
}

.admin-placeholder__desc {
  margin: 0 0 6px;
  color: #6b6b6b;
  font-size: 14px;
}

.admin-placeholder__path {
  margin: 0;
  color: #9a9a9a;
  font-size: 12px;
}
</style>
