import type { RouteRecordRaw } from 'vue-router'
import type { RoleCode } from '@/types/user'

/**
 * 路由元信息约定。
 *
 * <p>public：公开路由，登录与否都可访问（登录页 / 403 / 404 / 前台首页）；
 * requiresAuth：需要登录；roles：需要的角色（任一命中即可），由路由守卫强制校验。</p>
 */
declare module 'vue-router' {
  interface RouteMeta {
    /** 页面标题，用于 document.title */
    title?: string
    /** 公开路由标记 */
    public?: boolean
    /** 是否需要登录 */
    requiresAuth?: boolean
    /** 允许访问的角色；为空表示不限 */
    roles?: readonly RoleCode[]
  }
}

/** 后台公共角色：内容管理员及以上 */
const ADMIN_ROLES: readonly RoleCode[] = ['SUPER_ADMIN', 'CONTENT_ADMIN']

/**
 * 路由表。
 *
 * <p>前台：首页、校史沿革、文章资讯、影像图库、校友留言、校史投稿均为公开页面，
 * 个人中心需登录。后台 /admin 下按后台菜单逐页挂载：数据概览、内容管理、审核中心、系统管理；
 * 未匹配的后台路径兜底到占位页，避免菜单调整后出现 404。</p>
 */
export const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/FrontLayout.vue'),
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/client/Home.vue'),
        meta: { title: '首页', public: true }
      },
      {
        path: 'history',
        // 兼容种子数据中轮播图指向的旧地址 /timeline
        alias: '/timeline',
        name: 'History',
        component: () => import('@/views/client/history/index.vue'),
        meta: { title: '校史沿革', public: true }
      },
      {
        path: 'articles',
        name: 'ArticleList',
        component: () => import('@/views/client/article/index.vue'),
        meta: { title: '文章资讯', public: true }
      },
      {
        path: 'articles/:id',
        name: 'ArticleDetail',
        component: () => import('@/views/client/article/detail.vue'),
        meta: { title: '文章详情', public: true }
      },
      {
        path: 'albums',
        name: 'AlbumList',
        component: () => import('@/views/client/album/index.vue'),
        meta: { title: '影像图库', public: true }
      },
      {
        path: 'albums/:id',
        name: 'AlbumDetail',
        component: () => import('@/views/client/album/detail.vue'),
        meta: { title: '相册详情', public: true }
      },
      {
        path: 'messages',
        name: 'MessageBoard',
        component: () => import('@/views/client/message/index.vue'),
        meta: { title: '校友留言', public: true }
      },
      {
        path: 'contributions',
        name: 'Contribution',
        component: () => import('@/views/client/contribution/index.vue'),
        meta: { title: '校史投稿', public: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/client/profile/index.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      }
    ]
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/Register.vue'),
    meta: { title: '注册', public: true }
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: { name: 'AdminDashboard' },
    meta: { title: '后台管理', requiresAuth: true, roles: ADMIN_ROLES },
    children: [
      {
        path: 'dashboard',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/Dashboard.vue'),
        meta: { title: '数据概览', requiresAuth: true, roles: ADMIN_ROLES }
      },
      /* ---------------- 内容管理 ---------------- */
      {
        path: 'content/category',
        name: 'AdminCategory',
        component: () => import('@/views/admin/content/CategoryList.vue'),
        meta: { title: '栏目管理', requiresAuth: true, roles: ADMIN_ROLES }
      },
      {
        path: 'content/article',
        name: 'AdminArticle',
        component: () => import('@/views/admin/content/ArticleList.vue'),
        meta: { title: '文章管理', requiresAuth: true, roles: ADMIN_ROLES }
      },
      {
        path: 'content/history-event',
        name: 'AdminHistoryEvent',
        component: () => import('@/views/admin/content/HistoryEventList.vue'),
        meta: { title: '大事记管理', requiresAuth: true, roles: ADMIN_ROLES }
      },
      {
        path: 'content/album',
        name: 'AdminAlbum',
        component: () => import('@/views/admin/content/AlbumList.vue'),
        meta: { title: '相册管理', requiresAuth: true, roles: ADMIN_ROLES }
      },
      {
        path: 'content/photo',
        name: 'AdminPhoto',
        component: () => import('@/views/admin/content/PhotoList.vue'),
        meta: { title: '照片管理', requiresAuth: true, roles: ADMIN_ROLES }
      },
      {
        path: 'content/banner',
        name: 'AdminBanner',
        component: () => import('@/views/admin/content/BannerList.vue'),
        meta: { title: '轮播图管理', requiresAuth: true, roles: ADMIN_ROLES }
      },
      /* ---------------- 审核中心 ---------------- */
      {
        path: 'audit/message',
        name: 'AdminMessageAudit',
        component: () => import('@/views/admin/audit/MessageAudit.vue'),
        meta: { title: '留言审核', requiresAuth: true, roles: ADMIN_ROLES }
      },
      {
        path: 'audit/contribution',
        name: 'AdminContributionAudit',
        component: () => import('@/views/admin/audit/ContributionAudit.vue'),
        meta: { title: '投稿审核', requiresAuth: true, roles: ADMIN_ROLES }
      },
      /* ---------------- 系统管理（仅超级管理员） ---------------- */
      {
        path: 'system/user',
        name: 'AdminUser',
        component: () => import('@/views/admin/system/UserList.vue'),
        meta: { title: '用户管理', requiresAuth: true, roles: ['SUPER_ADMIN'] }
      },
      {
        path: 'system/role',
        name: 'AdminRole',
        component: () => import('@/views/admin/system/RoleList.vue'),
        meta: { title: '角色管理', requiresAuth: true, roles: ['SUPER_ADMIN'] }
      },
      {
        path: 'system/config',
        name: 'AdminConfig',
        component: () => import('@/views/admin/system/ConfigForm.vue'),
        meta: { title: '系统配置', requiresAuth: true, roles: ['SUPER_ADMIN'] }
      },
      {
        // 动态菜单中的未实现页面统一兜底到占位页，避免菜单点击后 404
        path: ':pathMatch(.*)*',
        name: 'AdminPlaceholder',
        component: () => import('@/views/admin/Placeholder.vue'),
        meta: { title: '功能页面', requiresAuth: true, roles: ADMIN_ROLES }
      }
    ]
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { title: '无访问权限', public: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在', public: true }
  }
]

export default routes
