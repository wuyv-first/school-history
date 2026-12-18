<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AdminMenu from '@/components/admin/AdminMenu.vue'
import AppLogo from '@/components/common/AppLogo.vue'
import { useMenuStore } from '@/stores/menu'
import { useUserStore } from '@/stores/user'
import { findMenuTrail } from '@/utils/menu'
import type { MenuNode } from '@/types/menu'

/**
 * 后台三段式布局：侧边栏 + 顶部栏 + 内容区。
 *
 * <p>侧边菜单来自 `GET /api/user/menus`，由后端按角色过滤后下发，因此"无权限菜单不显示"
 * 由服务端保证；前端仅处理加载中 / 加载失败 / 空数据三种状态。
 * 顶部栏展示面包屑（由菜单树推导）、当前用户与退出登录入口。</p>
 */
const route = useRoute()
const router = useRouter()
const menuStore = useMenuStore()
const userStore = useUserStore()

/** 当前高亮菜单：直接用路由路径与菜单 path 对齐 */
const activeMenu = computed<string>(() => route.path)

/** 面包屑链路：后台管理 / 一级菜单 / 二级菜单 */
const breadcrumbs = computed<string[]>(() => {
  const trail: MenuNode[] | null = findMenuTrail(menuStore.menus, route.path)
  if (trail && trail.length > 0) {
    return ['后台管理', ...trail.map((node) => node.permName)]
  }
  const fallback = typeof route.meta.title === 'string' ? route.meta.title : '后台管理'
  return ['后台管理', fallback]
})

onMounted(() => {
  void menuStore.loadMenus()
})

/** 重新加载菜单（失败重试） */
function handleRetry(): void {
  void menuStore.loadMenus(true)
}

/**
 * 顶部用户下拉菜单。
 *
 * @param command 菜单项标识：front-返回前台 / logout-退出登录
 */
function handleCommand(command: string | number | object): void {
  if (command === 'front') {
    void router.push({ name: 'Home' })
    return
  }
  if (command === 'logout') {
    userStore.logout()
    menuStore.reset()
    ElMessage.success('已退出登录')
    void router.push({ name: 'Login' })
  }
}
</script>

<template>
  <el-container class="admin-layout">
    <el-aside class="admin-aside" width="220px">
      <div class="admin-aside__brand">
        <AppLogo />
        <span class="admin-aside__badge">后台</span>
      </div>

      <div class="admin-aside__menu">
        <el-skeleton v-if="menuStore.loading && !menuStore.loaded" :rows="5" animated />

        <div v-else-if="menuStore.errorMessage" class="admin-aside__state">
          <p class="admin-aside__state-text">{{ menuStore.errorMessage }}</p>
          <el-button size="small" @click="handleRetry">重新加载</el-button>
        </div>

        <el-empty
          v-else-if="menuStore.isEmpty"
          class="admin-aside__empty"
          description="当前角色暂无可用菜单"
          :image-size="72"
        />

        <el-menu v-else :default-active="activeMenu" router class="admin-menu">
          <AdminMenu :items="menuStore.menus" />
        </el-menu>
      </div>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item v-for="(item, index) in breadcrumbs" :key="`${item}-${index}`">
            {{ item }}
          </el-breadcrumb-item>
        </el-breadcrumb>

        <el-dropdown trigger="click" @command="handleCommand">
          <span class="admin-header__user">
            <span class="admin-header__avatar">{{ userStore.displayName.slice(0, 1) || '?' }}</span>
            <span class="admin-header__name">{{ userStore.displayName }}</span>
            <el-tag v-for="role in userStore.roles" :key="role" type="info" size="small">{{ role }}</el-tag>
            <span class="admin-header__arrow">▾</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="front">返回前台</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.admin-layout {
  min-height: 100vh;
}

.admin-aside {
  display: flex;
  flex-direction: column;
  background: #1f2430;
  color: #fff;
}

.admin-aside__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 60px;
  flex: 0 0 60px;
  padding: 0 18px;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.admin-aside__badge {
  padding: 1px 6px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 4px;
  font-size: 12px;
}

.admin-aside__menu {
  flex: 1;
  overflow-y: auto;
  padding: 12px 8px;
}

.admin-aside__state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 24px 8px;
}

.admin-aside__state-text {
  margin: 0;
  color: rgba(255, 255, 255, 0.7);
  font-size: 13px;
  text-align: center;
}

.admin-aside__empty {
  --el-empty-description-color: rgba(255, 255, 255, 0.6);
}

.admin-menu {
  background: transparent;
  border-right: none;
}

.admin-menu :deep(.el-menu-item),
.admin-menu :deep(.el-sub-menu__title) {
  color: rgba(255, 255, 255, 0.78);
  border-radius: 6px;
}

.admin-menu :deep(.el-menu-item:hover),
.admin-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.admin-menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: #8c1c13;
}

.admin-menu :deep(.el-menu) {
  background: transparent;
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  background: #fff;
  border-bottom: 1px solid #eae4da;
}

.admin-header__user {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.admin-header__avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #8c1c13;
  color: #fff;
  font-size: 13px;
}

.admin-header__name {
  color: #4a4a4a;
  font-size: 14px;
}

.admin-header__arrow {
  color: #9a9a9a;
  font-size: 12px;
}

.admin-main {
  padding: 24px;
  background: #f4f5f7;
}
</style>
