<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppLogo from '@/components/common/AppLogo.vue'
import { getPublicConfigApi } from '@/api/public/config'
import { useUserStore } from '@/stores/user'
import type { PublicConfig } from '@/types/client'

/**
 * 前台布局：顶部导航 + 内容区 + 页脚。
 *
 * <p>业务页面通过 <router-view /> 渲染，本组件只负责公共框架、登录态展示与
 * 页脚站点信息（来自 /api/public/config，未登录也可读取）。</p>
 */
const router = useRouter()
const userStore = useUserStore()

/** 站点公开配置，请求失败时页面仍可正常浏览 */
const config = ref<PublicConfig>({})

/** 前台导航项 */
const navItems = [
  { label: '首页', path: '/' },
  { label: '校史沿革', path: '/history' },
  { label: '文章资讯', path: '/articles' },
  { label: '影像图库', path: '/albums' },
  { label: '校友留言', path: '/messages' },
  { label: '校史投稿', path: '/contributions' }
]

/** 加载站点配置（失败静默，不影响浏览） */
async function loadConfig(): Promise<void> {
  try {
    config.value = await getPublicConfigApi()
  } catch {
    config.value = {}
  }
}

function goLogin(): void {
  void router.push({ name: 'Login' })
}

function goRegister(): void {
  void router.push({ name: 'Register' })
}

function goAdmin(): void {
  void router.push({ name: 'AdminDashboard' })
}

function handleLogout(): void {
  userStore.logout()
  void router.push({ name: 'Home' })
}

/**
 * 用户下拉菜单指令分发。
 *
 * @param command 菜单指令
 */
function handleCommand(command: string): void {
  if (command === 'profile') {
    void router.push({ name: 'Profile' })
    return
  }
  if (command === 'admin') {
    goAdmin()
    return
  }
  handleLogout()
}

onMounted(() => {
  void loadConfig()
})
</script>

<template>
  <el-container class="front-layout">
    <el-header class="front-header">
      <AppLogo />
      <nav class="front-nav">
        <router-link v-for="item in navItems" :key="item.path" class="front-nav__link" :to="item.path">
          {{ item.label }}
        </router-link>
      </nav>
      <div class="front-actions">
        <template v-if="userStore.isLoggedIn">
          <el-dropdown trigger="click" @command="handleCommand">
            <span class="front-user">
              <el-avatar :size="30" :src="userStore.userInfo?.avatar || undefined" class="front-user__avatar">
                {{ userStore.displayName.slice(0, 1) || 'U' }}
              </el-avatar>
              <span class="front-user__name">{{ userStore.displayName }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item v-if="userStore.isAdmin" command="admin">后台管理</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button link @click="goLogin">登录</el-button>
          <el-button type="primary" @click="goRegister">注册</el-button>
        </template>
      </div>
    </el-header>

    <el-main class="front-main">
      <router-view />
    </el-main>

    <el-footer class="front-footer">
      <div class="front-footer__inner">
        <div class="front-footer__brand">
          <span class="front-footer__name">{{ config.siteName || '校史馆' }}</span>
          <span class="front-footer__intro">{{ config.siteIntro || '记录学校发展历程，珍藏校园记忆。' }}</span>
        </div>
        <div class="front-footer__contact">
          <span v-if="config.address">校址：{{ config.address }}</span>
          <span v-if="config.contactPhone">电话：{{ config.contactPhone }}</span>
          <span v-if="config.contactEmail">邮箱：{{ config.contactEmail }}</span>
        </div>
        <div class="front-footer__bottom">
          <span>{{ config.icpNumber || '课程设计演示项目' }}</span>
          <span>© {{ new Date().getFullYear() }} {{ config.siteName || '校史馆' }}</span>
        </div>
      </div>
    </el-footer>
  </el-container>
</template>

<style scoped>
.front-layout {
  min-height: 100vh;
  font-size: 14px;
  background: #f7f5f1;
}

.front-header {
  display: flex;
  align-items: center;
  gap: 32px;
  height: 64px;
  padding: 0 32px;
  background: #fff;
  border-bottom: 1px solid #eae4da;
}

.front-nav {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
}

.front-nav__link {
  color: #4a4a4a;
  font-size: 15px;
  text-decoration: none;
}

.front-nav__link.router-link-active {
  color: #8c1c13;
  font-weight: 600;
}

.front-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.front-user {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #4a4a4a;
  font-size: 14px;
  outline: none;
}

.front-user__avatar {
  background: #8c1c13;
  color: #fff;
  font-size: 13px;
}

.front-main {
  padding: 24px 32px 32px;
}

.front-footer {
  height: auto;
  padding: 22px 32px 18px;
  color: #8a8a8a;
  background: #fff;
  border-top: 1px solid #eae4da;
}

.front-footer__inner {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px 24px;
  max-width: 1200px;
  margin: 0 auto;
  font-size: 13px;
}

.front-footer__brand {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.front-footer__name {
  color: #4a4a4a;
  font-size: 15px;
  letter-spacing: 2px;
}

.front-footer__contact {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
}

.front-footer__bottom {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  width: 100%;
  padding-top: 10px;
  border-top: 1px dashed #eae4da;
  color: #a5a5a5;
  font-size: 12px;
}

@media (max-width: 720px) {
  .front-header {
    height: auto;
    flex-wrap: wrap;
    gap: 12px;
    padding: 12px 16px;
  }

  .front-nav {
    order: 3;
    width: 100%;
  }

  .front-main {
    padding: 16px;
  }
}
</style>
