<script setup lang="ts">
import type { MenuNode } from '@/types/menu'

/**
 * 后台侧边菜单的递归渲染组件。
 *
 * <p>有子节点的目录渲染为 el-sub-menu，叶子菜单渲染为 el-menu-item；
 * 菜单项 index 直接用后端下发的路由路径，配合 el-menu 的 router 模式完成跳转。</p>
 */
const props = defineProps<{
  /** 当前层级的菜单节点 */
  items: MenuNode[]
}>()

/** 判断是否目录（有子菜单即视为目录） */
function isDirectory(node: MenuNode): boolean {
  return node.children.length > 0
}

/** 目录与菜单的统一 index：优先路由路径，缺失时退化为ID */
function menuIndex(node: MenuNode): string {
  return node.path ?? node.id
}
</script>

<template>
  <template v-for="item in props.items" :key="item.id">
    <el-sub-menu v-if="isDirectory(item)" :index="menuIndex(item)">
      <template #title>
        <span class="admin-menu__label">{{ item.permName }}</span>
      </template>
      <AdminMenu :items="item.children" />
    </el-sub-menu>
    <el-menu-item v-else :index="menuIndex(item)">
      <span class="admin-menu__label">{{ item.permName }}</span>
    </el-menu-item>
  </template>
</template>

<style scoped>
.admin-menu__label {
  font-size: 14px;
}
</style>
