<script setup lang="ts">
/**
 * 站点标识：前后台布局共用。
 */
</script>

<template>
  <router-link class="app-logo" to="/">
    <span class="app-logo__mark">史</span>
    <span class="app-logo__text">校史馆</span>
  </router-link>
</template>

<style scoped>
.app-logo {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: inherit;
  text-decoration: none;
}

.app-logo__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: #8c1c13;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
}

.app-logo__text {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 2px;
}
</style>
