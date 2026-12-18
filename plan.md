# 校史 Web 网站 · 开发实施计划（MVP / 7 天）

> 文档性质：实施计划，不含任何业务代码。
> 适用范围：课程设计 MVP 版本，严格遵守已确认的全局规则（技术栈、命名、接口、权限、交付）。
> 项目根目录：`d:\JavaAndWeb`

---

## 0. 目录

1. 范围与边界
2. 关键决策与约束澄清
3. 系统架构与目录结构
4. 模块划分清单（M01–M18）
5. 数据库设计概要（10 张表）
6. 接口契约清单（三级前缀）
7. 完整文件清单
8. 模块依赖关系与严格开发顺序
9. 7 天开发计划（每日任务 / 交付物 / 验收）
10. 课程设计核心得分点映射
11. 环境变量与配置项
12. 质量与验收标准（DoD）
13. 风险与应对
14. 变更控制

---

## 1. 范围与边界

### 1.1 交付范围（只做这些）

| 端 | 功能 | 说明 |
|---|---|---|
| 前台 | 首页 | 站点信息 + 校史简述 + 推荐文章 + 最新时间轴节点 + 图库精选 |
| 前台 | 校史时间轴 | Vue3 页面内嵌 React 18 时间轴组件（核心亮点） |
| 前台 | 文章资讯 | 分类筛选 + 分页列表 + 详情 |
| 前台 | 影像图库 | 图片分页列表 + 预览 |
| 前台 | 校友留言 | 登录后提交留言，审核通过后公开展示 |
| 前台 | 校史投稿 | 登录后提交投稿，走审核流，个人可查状态 |
| 前台 | 个人中心 | 个人资料、我的留言、我的投稿、我的收藏 |
| 前台 | 全站搜索 | 关键词模糊匹配（文章 / 时间轴 / 图库），分页 |
| 前台 | 我的收藏 | 登录后可收藏文章 / 图片 / 时间轴节点，个人中心查看与取消（仅本人可见） |
| 后台 | 数据概览 | 统计卡片（内容量、待审计数、用户数）+ 待办快捷入口 |
| 后台 | 内容管理 | 文章、分类、时间轴、图库四类内容的增删改查与发布 |
| 后台 | 留言审核 | 待审 / 通过 / 驳回 |
| 后台 | 投稿审核 | 待审 / 通过（通过可选择转为文章草稿）/ 驳回 |
| 后台 | 用户管理 | 用户列表、启用禁用、重置密码、分配角色 |
| 后台 | 角色管理 | SUPER_ADMIN / CONTENT_ADMIN / USER 三角色维护 |
| 后台 | 系统配置 | 站点名称、校史简介、联系方式、备案信息等键值配置 |

### 1.2 明确禁止项（不得实现）

VR 全景、AI 问答、全文检索（ES / MySQL 全文索引）、多语言 i18n、移动端深度适配（仅做基础响应式）、短信/邮箱验证、评论/点赞/关注等未列出的社交功能。

> 边界判定原则：任何不在 1.1 表格中的功能，一律不写、不加、不预留。

---

## 2. 关键决策与约束澄清

| 编号 | 决策点 | 结论 | 理由 |
|---|---|---|---|
| D1 | 「全站搜索」与「禁止全文检索」的冲突 | 采用**单表 `LIKE '%kw%'` 模糊匹配**（标题/摘要/标签），不建全文索引、不引 ES | 满足目录内的搜索需求，同时守住「禁止全文检索」红线 |
| D2 | React 跨框架接入方式 | **同一 Vite 工程内双插件**（`@vitejs/plugin-vue` + `@vitejs/plugin-react`），React 代码隔离在 `src/components/react/`，通过 Vue 适配层 `TimelineWrapper.vue` 挂载 | 避免独立的 React 库工程带来的构建/发包链路，7 天内可稳定交付；React 目录零 Vue 依赖，后续可平滑抽包 |
| D3 | 数据概览图表 | **统计卡片 + 待办入口**，不引入 ECharts | 遵守「不得自行新增依赖」 |
| D4 | 文章正文编辑 | **不做富文本编辑器**，正文为纯文本，前端用 `white-space: pre-wrap` 渲染 | 零新增依赖，且彻底规避 `v-html` XSS 风险 |
| D5 | RBAC 落地粒度 | `sys_role` + `sys_user_role` 两表；权限点以**角色码**为最小单位，后端用 `@PreAuthorize("hasAnyRole('X')")`，前端用路由 `meta.roles` + `v-permission` 指令 | 覆盖「三级角色 + 双重防护」，不为 MVP 引入菜单权限表带来的复杂度 |
| D6 | 文件存储 | **对象存储直传**（七牛云 / 腾讯云 COS，`UPLOAD_PROVIDER` 切换），服务端不落本地磁盘，接口只返回访问 URL；不引入官方 SDK，用 JDK `HttpClient` + 自实现签名（七牛 HMAC-SHA1 上传凭证、COS 签名 v5） | 满足「禁止服务器本地磁盘」要求，同时守住「不得新增依赖」红线 |
| D7 | 逻辑删除 | 全表 `is_deleted`（0 正常 / 1 删除），MyBatis-Plus 全局逻辑删除配置 | 全局规则硬性要求 |
| D8 | 分页 | URI 传 `pageNum` / `pageSize`，返回 `PageResult<T>`（`records/total/pageNum/pageSize`），外层仍包在统一返回体 `data` 中 | 全局规则硬性要求 |
| D9 | 接口文档 | Knife4j 分三组：`public` / `user` / `admin` | 与三级前缀一一对应，便于验收演示 |
| D10 | 环境变量 | 数据库、JWT 密钥、对象存储密钥与存储桶、CORS、前端 API 基址全部走环境变量，`application.yml` 只写占位符 | 全局规则「禁止硬编码密钥密码」 |

---

## 3. 系统架构与目录结构

### 3.1 分层

```
浏览器
  └─ Vue3 SPA (Vite + TS + Element Plus + Pinia + Router + Axios)
       ├─ layouts: FrontLayout / AdminLayout
       ├─ views:   前台 8 个页面 + 后台 7 个模块页面
       └─ components/react: React 18 时间轴（经 TimelineWrapper.vue 适配挂载）
                 │  Axios（统一拦截 + JWT 注入 + 统一错误提示）
                 ▼
  /api/public/**   /api/user/**   /api/admin/**        ← 三级前缀 + Spring Security 过滤链
                 ▼
  Controller → Service(接口) → ServiceImpl → Mapper(MyBatis-Plus) → MySQL 8.0
       └─ common: Result / 异常 / 枚举 / JWT 工具       └─ config: Security / MP / Knife4j / CORS
```

### 3.2 顶层目录

```
d:\JavaAndWeb
├── plan.md                 ← 本文档
├── backend/                ← Spring Boot 3.2 单模块 Maven 工程
└── frontend/               ← Vue3 + Vite + TS 工程（内含 React 时间轴子目录）
```

---

## 4. 模块划分清单（M01–M18）

| 编号 | 模块 | 所属端 | 关键内容 | 依赖 |
|---|---|---|---|---|
| M01 | 数据库与初始化 | 后端 | 10 张表 DDL、索引、种子数据（3 角色 / 1 超管 / 演示内容） | — |
| M02 | 后端公共层 | 后端 | `Result`、`ResultCode`、`PageResult`、业务异常、全局异常处理、常量、枚举、`JwtUtils`、`SecurityUtils` | M01 |
| M03 | 后端基础设施配置 | 后端 | MyBatis-Plus（分页/逻辑删除/自动填充）、Jackson、CORS、Knife4j、上传路径映射 | M02 |
| M04 | 认证与鉴权 | 后端 | 登录/注册/当前用户/改密、JWT 过滤器、401/403 处理、`@PreAuthorize` 三前缀 | M03 |
| M05 | 用户与角色管理 | 后端 | 用户 CRUD/禁用/重置密码/分配角色；角色 CRUD 与角色-用户关系 | M04 |
| M06 | 系统配置 | 后端 | 键值配置读写（前台只读公开项，后台可改） | M04 |
| M07 | 内容管理 | 后端 | 分类、文章、时间轴事件、图库图片的 CRUD 与发布状态 | M04 |
| M08 | 用户互动 | 后端 | 校友留言提交/我的留言、校史投稿提交/我的投稿 | M07 |
| M09 | 内容审核 | 后端 | 留言审核、投稿审核（通过可生成文章草稿） | M08 |
| M10 | 数据概览 | 后端 | 内容统计、待审数量、用户统计、近 7 日互动趋势 | M07/M09 |
| M11 | 全站搜索 | 后端 | 跨文章/时间轴/图库的 `LIKE` 聚合搜索（分类型返回 + 分页） | M07 |
| M12 | 文件上传 | 后端 | 图片上传、类型与大小校验、返回可访问 URL | M03 |
| M13 | 前端工程基础 | 前端 | Vite/TS strict、Axios 封装、Pinia、路由与守卫、双布局、类型定义、全局样式、`v-permission` | M04 接口冻结 |
| M14 | 前台页面 | 前端 | 首页、文章列表/详情、图库、留言、投稿、全站搜索、个人中心、登录/注册 | M13 |
| M15 | React 时间轴 | 前端 | React 18 + TS 时间轴组件 + Vue 适配层 + 事件回流 + 卸载清理 | M13 |
| M16 | 后台管理页面 | 前端 | 概览、内容管理 6 类（文章/栏目/大事记/相册/照片/轮播）、审核 2 类、用户、角色、系统配置 | M13/M15 无强依赖（可与 M15 并行） |
| M17 | 测试与质量 | 两端 | Vitest + c8（前端）、JUnit 5 + Mockito（后端可选） | M14–M16 |
| M18 | 部署与交付 | 交付 | 打包、部署说明、演示脚本、接口清单归档 | 全部 |

---

## 5. 数据库设计概要（10 张表）

> 库名：`school_history`，字符集 `utf8mb4`，引擎 InnoDB。**所有表**均含 `id`(bigint 自增主键)、`create_time`(datetime)、`update_time`(datetime)、`is_deleted`(tinyint 默认 0)。

| 表名 | 用途 | 关键业务字段（除公共四字段外） |
|---|---|---|
| `sys_user` | 用户 | `username`(唯一)、`password`(BCrypt)、`nickname`、`avatar`、`email`、`phone`、`status`(1 正常/0 禁用)、`last_login_time` |
| `sys_role` | 角色 | `role_code`(唯一：SUPER_ADMIN/CONTENT_ADMIN/USER)、`role_name`、`description`、`sort` |
| `sys_user_role` | 用户-角色 | `user_id`、`role_id`（唯一联合索引） |
| `article_category` | 文章分类 | `name`(唯一)、`sort`、`description` |
| `article` | 文章资讯 | `title`、`category_id`、`cover_url`、`summary`、`content`(纯文本)、`author`、`status`(0 草稿/1 已发布)、`view_count`、`is_top`、`publish_time` |
| `timeline_event` | 校史时间轴节点 | `year`、`month`、`title`、`description`、`image_url`、`sort`、`status`(0 隐藏/1 展示) |
| `gallery_image` | 影像图库 | `title`、`image_url`、`description`、`category`、`shoot_year`、`sort`、`status` |
| `message` | 校友留言 | `user_id`、`content`、`audit_status`(0 待审/1 通过/2 驳回)、`audit_remark`、`auditor_id`、`audit_time` |
| `contribution` | 校史投稿 | `user_id`、`title`、`content`、`contact`、`attach_url`、`audit_status`、`audit_remark`、`auditor_id`、`audit_time` |
| `sys_config` | 系统配置 | `config_key`(唯一)、`config_value`(varchar 500)、`description`、`is_public`(0/1 是否前台可读) |

索引约定：`username`/`role_code`/`config_key`/`category.name` 唯一索引；列表查询字段（`status`、`audit_status`、`year`、`create_time`、`user_id`）建普通索引；`article.title`、`timeline_event.title`、`gallery_image.title` 建普通索引以支撑 `LIKE` 搜索。

种子数据：3 条角色、1 个 SUPER_ADMIN（初始密码走环境变量注入的默认值，首次登录后可改）、3 个演示分类 + 3 篇文章、5 个时间轴节点、1 个相册 + 3 张照片、1 张轮播图、2 条审核状态不同的留言、1 条投稿、6 项系统配置。

---

## 6. 接口契约清单（三级前缀）

> 统一返回体 `{ code, message, data }`；分页入参 `pageNum` / `pageSize`；分页出参 `data.records / data.total / data.pageNum / data.pageSize`。

### 6.1 `/api/public/**`（免登录）

| 方法 | 路径 | 功能 |
|---|---|---|
| POST | `/api/public/auth/login` | 登录，返回 token + 用户信息 + 角色码 |
| POST | `/api/public/auth/register` | 注册（固定 USER 角色） |
| GET | `/api/public/health` | 健康检查（Day1 冒烟） |
| GET | `/api/public/home/overview` | 首页聚合数据（配置 + 推荐文章 + 最新时间轴 + 精选图库） |
| GET | `/api/public/config` | 公开系统配置 |
| GET | `/api/public/categories` | 分类列表 |
| GET | `/api/public/articles` | 文章分页（分类/关键词） |
| GET | `/api/public/articles/{id}` | 文章详情（浏览量 +1） |
| GET | `/api/public/timeline` | 时间轴节点列表（按年份排序） |
| GET | `/api/public/gallery` | 图库分页 |
| GET | `/api/public/messages` | 已审核通过的留言分页 |
| GET | `/api/public/search` | 全站搜索（`keyword`、`type`、`pageNum`、`pageSize`） |

### 6.2 `/api/user/**`（登录用户及以上）

| 方法 | 路径 | 功能 |
|---|---|---|
| GET / PUT | `/api/user/profile` | 查看 / 修改个人资料 |
| PUT | `/api/user/password` | 修改密码（校验旧密码，BCrypt 重加密） |
| POST | `/api/user/messages` | 提交校友留言（初始待审） |
| GET | `/api/user/messages` | 我的留言分页（含审核状态） |
| DELETE | `/api/user/messages/{id}` | 删除自己的留言（逻辑删除） |
| POST | `/api/user/contributions` | 提交校史投稿 |
| GET | `/api/user/contributions` | 我的投稿分页 |
| DELETE | `/api/user/contributions/{id}` | 删除自己的待审投稿（逻辑删除） |
| POST | `/api/user/upload/image` | 上传图片（投稿附件 / 头像） |
| POST | `/api/user/upload/images` | 批量上传图片（一次最多 9 张） |
| POST | `/api/user/collections` | 收藏文章 / 图片 / 时间轴节点（重复收藏幂等） |
| GET | `/api/user/collections` | 我的收藏分页（可按目标类型筛选） |
| DELETE | `/api/user/collections/{id}` | 取消收藏（仅本人） |
| GET | `/api/user/collections/check` | 查询是否已收藏（详情页状态回显） |

### 6.3 `/api/admin/**`（角色校验）

| 方法 | 路径 | 功能 | 允许角色 |
|---|---|---|---|
| GET | `/api/admin/statistics` | 数据概览统计 | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/articles` | 文章管理（含发布/下架，GET `/{id}` 供编辑回显） | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/categories` | 栏目管理 | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/history-events` | 大事记管理 | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/albums` | 相册管理 | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/photos` | 照片管理 | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/banners` | 轮播图管理 | SUPER_ADMIN、CONTENT_ADMIN |
| POST | `/api/admin/upload/image` | 后台图片上传 | SUPER_ADMIN、CONTENT_ADMIN |
| POST | `/api/admin/upload/images` | 后台批量图片上传（一次最多 9 张） | SUPER_ADMIN、CONTENT_ADMIN |
| GET | `/api/admin/messages` | 留言列表（按审核状态筛） | SUPER_ADMIN、CONTENT_ADMIN |
| PUT | `/api/admin/messages/{id}/audit` | 留言审核 | SUPER_ADMIN、CONTENT_ADMIN |
| DELETE | `/api/admin/messages/{id}` | 删除留言 | SUPER_ADMIN |
| GET | `/api/admin/contributions` | 投稿列表 | SUPER_ADMIN、CONTENT_ADMIN |
| PUT | `/api/admin/contributions/{id}/audit` | 投稿审核（可转文章草稿） | SUPER_ADMIN、CONTENT_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/users` | 用户管理（禁用/重置密码/分配角色） | SUPER_ADMIN |
| GET/POST/PUT/DELETE | `/api/admin/roles` | 角色管理 | SUPER_ADMIN |
| GET/PUT | `/api/admin/config` | 系统配置读写 | SUPER_ADMIN |

---

## 7. 完整文件清单

> 命名遵循全局规则；Controller/Service 均带接口与实现分离；每个 Controller 方法必须有 `@Operation` 功能说明，Service 核心逻辑必须有中文注释。

### 7.1 后端（`backend/`，公共层 + 鉴权 / 系统管理 / 内容管理 / 互动 / 文件上传已落地）

```
backend/
├── pom.xml                                      # Spring Boot 3.2 / MP / MySQL / Security / JWT / Knife4j / Lombok
├── .env.example                                 # 环境变量样例（不含真实密钥）
└── src/
    ├── main/
    │   ├── java/com/school/history/
    │   │   ├── SchoolHistoryApplication.java            # 启动类
    │   │   ├── common/
    │   │   │   ├── result/
    │   │   │   │   ├── Result.java                      # 统一返回体 code/message/data
    │   │   │   │   ├── ResultCode.java                  # 业务码枚举
    │   │   │   │   └── PageResult.java                  # 分页返回结构
    │   │   │   ├── exception/
    │   │   │   │   ├── BusinessException.java
    │   │   │   │   └── GlobalExceptionHandler.java      # 参数校验/业务/鉴权/兜底异常
    │   │   ├── config/
    │   │   │   ├── MybatisPlusConfig.java               # 分页插件
    │   │   │   ├── MyMetaObjectHandler.java             # create_time/update_time 自动填充
    │   │   │   ├── Knife4jConfig.java                   # public/user/admin 三分组
    │   │   │   ├── CorsConfig.java                      # 跨域配置（CORS）
    │   │   │   └── UploadProperties.java                # 对象存储配置（七牛 / COS，密钥走环境变量）
    │   │   ├── security/
    │   │   │   ├── SecurityConfig.java                  # 三前缀过滤链、BCrypt、方法级鉴权
    │   │   │   ├── JwtAuthenticationFilter.java / JwtUtils.java
    │   │   │   ├── JwtAuthenticationEntryPoint.java     # 401
    │   │   │   ├── JwtAccessDeniedHandler.java          # 403
    │   │   │   └── LoginUser.java / UserDetailsServiceImpl.java
    │   │   ├── utils/             # SecurityUtils（当前登录用户/角色判定）、CodeGenerator
    │   │   ├── entity/            # 14 个实体：SysUser / SysRole / SysUserRole / SysPermission /
    │   │   │                      # SysRolePermission / Category / Article / HistoryEvent /
    │   │   │                      # PhotoAlbum / Photo / Banner / Message / Contribution / UserCollection
    │   │   ├── mapper/            # 与实体一一对应的 Mapper 接口 + 4 个自定义 SQL XML
    │   │   │                      # （ArticleMapper / SysPermissionMapper / SysUserRoleMapper / SysRolePermissionMapper）
    │   │   ├── service/
    │   │   │   ├── AuthService / SysUserService / SysRoleService / SysPermissionService
    │   │   │   ├── CategoryService / ArticleService / HistoryEventService
    │   │   │   ├── PhotoAlbumService / PhotoService / BannerService
    │   │   │   ├── MessageService / ContributionService / CollectionService
    │   │   │   ├── FileUploadService / FileStorageService（七牛 / COS / 未配置兜底）
    │   │   │   └── impl/          # 上述接口的实现类
    │   │   └── controller/
    │   │       ├── publicapi/     # AuthController CategoryPublicController ArticlePublicController
    │   │       │                  # HistoryEventPublicController PhotoAlbumPublicController
    │   │       │                  # PhotoPublicController BannerPublicController
    │   │       │                  # MessagePublicController ContributionPublicController
    │   │       ├── user/          # UserProfileController MessageUserController
    │   │       │                  # ContributionUserController CollectionUserController
    │   │       │                  # UploadUserController
    │   │       └── admin/         # AdminUserController AdminRoleController AdminPermissionController
    │   │                          # CategoryAdminController ArticleAdminController
    │   │                          # HistoryEventAdminController PhotoAlbumAdminController
    │   │                          # PhotoAdminController BannerAdminController
    │   │                          # MessageAdminController ContributionAdminController
    │   │                          # UploadAdminController
    │   ├── resources/
    │   │   ├── application.yml            # 仅占位符 + 公共配置
    │   │   ├── application-dev.yml        # 本地开发（读环境变量）
    │   │   ├── application-prod.yml       # 生产（读环境变量）
    │   │   └── mapper/                    # 自定义 SQL XML：ArticleMapper.xml
    │   │                                  # SysPermissionMapper.xml SysUserRoleMapper.xml
    │   │                                  # SysRolePermissionMapper.xml
    │   └── sql/
    │       ├── schema.sql                 # 15 张表 DDL + 索引（权限 5 / 内容 6 / 互动 3 / 配置 1）
    │       └── data.sql                   # 角色/超管/演示内容种子数据
    └── test/java/com/school/history/      # 已落地 7 个测试类（共 48 条用例）
        ├── controller/ArticleAdminApiTest.java
        ├── controller/AuthApiTest.java
        ├── controller/SystemManageApiTest.java
        ├── controller/ContentManageApiTest.java
        ├── controller/InteractionApiTest.java
        └── controller/FileUploadApiTest.java
```

### 7.2 前端（`frontend/`，骨架已落地，业务页面按模块补齐）

```
frontend/
├── package.json                 # vue/router/pinia/axios/element-plus + react/react-dom + plugin-vue/plugin-react + typescript/vue-tsc（vitest/c8 于 M17 追加）
├── vite.config.ts               # plugin-vue + plugin-react（仅 .tsx）+ @ 别名 + /api 开发代理
├── vitest.config.ts             # M17 追加：测试环境 + c8 覆盖率配置
├── tsconfig.json                # strict: true，覆盖 .ts/.d.ts/.tsx/.vue 与 vite.config.ts
├── index.html
├── .env.development             # VITE_API_BASE_URL / VITE_PROXY_TARGET
├── .env.production
└── src/
    ├── main.ts                        # 应用入口（Element Plus 按需注册 / Pinia / Router）
    ├── App.vue
    ├── env.d.ts
    ├── styles/
    │   ├── index.css                  # 全局重置 + 设计变量
    │   └── element-override.css       # 主题微调
    ├── types/
    │   ├── common.ts                  # ApiResult / PageResult / PageQuery
    │   ├── user.ts                    # UserInfo / RoleCode / LoginForm
    │   ├── content.ts                 # Category / Article / HistoryEvent / PhotoAlbum / Photo / Banner
    │   ├── interaction.ts             # Message / Contribution / AuditStatus
    │   └── admin.ts                   # DashboardStats / 管理端查询参数
    ├── utils/
    │   ├── request.ts                 # Axios 实例、JWT 注入、统一 code 处理、401 跳转
    │   ├── auth.ts                    # token/localStorage 读写
    │   ├── permission.ts              # hasAnyRole / hasPermission / isAdminRole
    │   └── format.ts                  # 日期、截断、状态文案映射
    ├── directives/
    │   └── permission.ts              # v-permission 按钮级隐藏
    ├── api/
    │   ├── auth.ts  article.ts  category.ts  timeline.ts  gallery.ts
    │   ├── message.ts  contribution.ts  search.ts  home.ts  upload.ts
    │   └── admin/
    │       ├── dashboard.ts  article.ts  category.ts  timeline.ts  gallery.ts
    │       ├── message.ts  contribution.ts  user.ts  role.ts  config.ts
    ├── stores/
    │   ├── index.ts                   # pinia 实例
    │   ├── user.ts                    # token、用户信息、角色、权限、登录/登出
    │   └── app.ts                     # 站点配置缓存、侧栏折叠（M16）
    ├── router/
    │   ├── index.ts
    │   ├── routes.ts                  # 前台/后台/认证路由 + meta.roles / meta.title
    │   └── guard.ts                   # 登录态 + 角色校验 + 动态标题
    ├── layouts/
    │   ├── FrontLayout.vue            # 顶栏 + 导航 + 搜索框 + 页脚
    │   └── AdminLayout.vue            # 侧边菜单（按角色过滤）+ 面包屑 + 用户菜单
    ├── components/
    │   ├── common/
    │   │   ├── AppLogo.vue             # 站点标识（前后台布局复用）
    │   │   ├── PagePagination.vue
    │   │   ├── EmptyState.vue
    │   │   ├── SearchBar.vue
    │   │   ├── ArticleCard.vue
    │   │   ├── ImageUploader.vue       # 上传 + 预览（后台/投稿复用）
    │   │   └── AuditTag.vue            # 审核状态标签
    │   ├── react/                      # ★ 跨框架核心目录（纯 React，零 Vue 依赖）
    │   │   ├── Timeline.tsx            # 时间轴主组件（受控：data / activeId / onSelect）
    │   │   ├── TimelineNode.tsx        # 单节点卡片
    │   │   ├── TimelineAxis.tsx        # 轴线与年份刻度
    │   │   ├── useTimelineLayout.ts    # 布局计算 Hook
    │   │   ├── types.ts                # TimelineItem / TimelineProps
    │   │   ├── timeline.css
    │   │   └── index.ts                # 对外导出
    │   └── TimelineWrapper.vue            # Vue→React 适配层（createRoot / props 同步 / unmount）
    ├── views/
    │   ├── auth/
    │   │   ├── Login.vue              # M13：登录表单 + 回跳
    │   │   └── Register.vue
    │   ├── client/                    # 前台页面（公开访问 + 登录后互动）
    │   │   ├── Home.vue
    │   │   ├── history/index.vue        # 校史沿革页，引用 TimelineWrapper
    │   │   ├── ArticleList.vue
    │   │   ├── ArticleDetail.vue
    │   │   ├── Gallery.vue
    │   │   ├── Message.vue
    │   │   ├── Contribution.vue
    │   │   ├── Search.vue
    │   │   └── Profile.vue
    │   ├── error/
    │   │   ├── 403.vue                 # 角色不足
    │   │   └── 404.vue                 # 通配路由兜底
    │   └── admin/
    │       ├── Dashboard.vue
    │       ├── content/
    │       │   ├── ArticleList.vue  ArticleEdit.vue
    │       │   ├── CategoryList.vue
    │       │   ├── TimelineList.vue  TimelineEdit.vue
    │       │   └── GalleryList.vue
    │       ├── audit/
    │       │   ├── MessageAudit.vue
    │       │   └── ContributionAudit.vue
    │       └── system/
    │           ├── UserList.vue
    │           ├── RoleList.vue
    │           └── ConfigForm.vue
    └── __tests__/（M17，示意）
        ├── utils/request.spec.ts
        ├── utils/format.spec.ts
        ├── store/user.spec.ts
        ├── components/AuditTag.spec.ts
        └── components/react/timeline.spec.ts
```

---

## 8. 模块依赖关系与严格开发顺序

### 8.1 依赖图

```
M01 数据库
  └─► M02 后端公共层
        └─► M03 基础设施配置 ──► M12 文件上传
              └─► M04 认证鉴权
                    ├─► M05 用户/角色 ─┐
                    ├─► M06 系统配置   │
                    └─► M07 内容管理 ◄─┘
                          ├─► M08 用户互动 ─► M09 内容审核 ─► M10 数据概览
                          └─► M11 全站搜索

后端接口冻结（Day3 末）
  └─► M13 前端基础
        ├─► M14 前台页面 ─► M17 前端测试
        ├─► M15 React 时间轴（M14 的 Timeline 页依赖它，可并行开发后合入）
        └─► M16 后台页面 ─► M17
                                └─► M18 部署交付
```

### 8.2 严格顺序（不可乱序）

1. **M01 → M02 → M03 → M04**：无鉴权时不得开始任何业务接口。
2. **M05 / M06 先于 M07**：内容管理需要「创建人 / 审核人」与角色校验，配置项被前台首页读取。
3. **M07 → M08 → M09 → M10 / M11**：审核与统计依赖内容与互动数据模型。
4. **Day3 末冻结接口**：以 Knife4j 全量自测通过为闸门，之后只允许「缺陷修复」，不允许「接口新增」。
5. **M13 → M14 / M15 / M16**：前端统一先把请求层、类型、路由守卫做稳，再开页面，禁止页面内裸写 Axios。
6. **M17 在 M14–M16 功能完成后统一进行**，与 M18 串行。

### 8.3 跨模块约定（一次性对齐，避免返工）

- 前端 `types/` 与后端 VO 字段一一对应，字段名统一小驼峰（库表为下划线，由 MP 映射）。
- 状态枚举前后端取值一致：`audit_status` 0/1/2，`article.status` 0/1，`sys_user.status` 0/1。
- 所有列表接口统一返回 `PageResult`；所有写接口返回 `Result<Void>` 或操作后的实体/ID。
- 图片 URL 由后端返回相对路径，前端用 `VITE_UPLOAD_BASE_URL` 拼接。
- ID 超过 JS 安全整数范围风险，后端 Jackson 将 Long 序列化为字符串，前端类型统一 `string`。

---

## 9. 7 天开发计划

### Day 1 · 数据库与后端骨架（M01/M02/M03）

| 项 | 内容 |
|---|---|
| 任务 | ① 冻结范围与接口契约；② 输出 10 张表 DDL + 索引 + 种子数据；③ 搭建 Maven 工程与依赖；④ 实现统一返回体、异常体系、分页结构、常量枚举；⑤ MP 分页/逻辑删除/自动填充；⑥ Knife4j 三分组、CORS、Jackson；⑦ 健康检查接口 |
| 交付物 | `sql/schema.sql`、`sql/data.sql`、`backend/pom.xml`、`common/**`、`config/**`、`application*.yml`、`.env.example`、`/api/public/health` 可访问、Knife4j 页面可打开 |
| 验收 | 后端 `mvn spring-boot:run` 启动无错；数据库 10 表建成；`/api/public/health` 返回 `code=200`；Knife4j 出现 public/user/admin 三组 |

### Day 2 · 认证鉴权与用户体系（M04/M05/M06/M12）

| 项 | 内容 |
|---|---|
| 任务 | ① `JwtUtils`（密钥/过期时间读环境变量）；② `SecurityConfig` 三前缀过滤链 + BCrypt + 方法级鉴权；③ JWT 过滤器、401/403 处理器；④ 登录/注册/当前用户/改密；⑤ 用户管理（禁用、重置密码、分配角色）；⑥ 角色管理；⑦ 系统配置读写；⑧ 图片上传与静态映射 |
| 交付物 | `config/security/**`、`AuthService(+Impl)`、`AuthController`、`AdminUserController`、`AdminRoleController`、`AdminConfigController`、`FileUploadService(+Impl)`、`FileStorageService`（七牛 / COS 双实现）、`UploadProperties`、`UploadUserController`、`UploadAdminController` |
| 验收 | 登录返回 token；无 token 访问 `/api/user/**` 得 401；USER 访问 `/api/admin/users` 得 403；SUPER_ADMIN 增删改查正常；上传图片可通过 URL 访问 |

### Day 3 · 业务后端与接口冻结（M07/M08/M09/M10/M11）

| 项 | 内容 |
|---|---|
| 任务 | ① 分类/文章 CRUD + 发布/下架 + 浏览量；② 时间轴/图库 CRUD；③ 留言提交与我的留言；④ 投稿提交与我的投稿；⑤ 留言审核、投稿审核（通过可生成文章草稿）；⑥ 前台公开接口（首页聚合、文章、时间轴、图库、已通过留言、公开配置）；⑦ 数据概览统计；⑧ 全站搜索 `LIKE` 聚合 |
| 交付物 | `entity/**`、`mapper/**` + 4 个 XML、`service/**`、`controller/publicapi|user|admin` 全部、`StatisticsMapper` |
| 验收 | Knife4j 逐接口自测通过（含分页、筛选、审核流）；三角色权限矩阵全绿；**接口清单在此刻冻结** |

### Day 4 · 前端骨架与前台浏览（M13 + M14 首批）

| 项 | 内容 |
|---|---|
| 任务 | ① Vite + TS strict 工程与双插件；② Axios 封装（JWT 注入、统一 code、401 跳转）；③ Pinia user/app、路由与守卫、双布局；④ 类型定义层；⑤ 登录/注册页；⑥ 首页；⑦ 文章列表/详情；⑧ 图库 |
| 交付物 | `package.json`、`vite.config.ts`、`tsconfig.json`、`index.html`、`.env.*`、`env.d.ts`、`utils/**`、`stores/**`、`router/**`、`layouts/**`、`types/**`、`api/**`、`components/common/AppLogo.vue`、`views/auth/Login.vue`、`views/error/403|404.vue`、`views/client/Home.vue`、`views/admin/Dashboard.vue` |
| 验收 | 登录后按角色跳转正确；前台页面对接真实接口无 mock；`USER` 直接访问 `/admin` 被守卫拦截；刷新页面登录态保持 |

### Day 5 · 前台完成与 React 跨框架时间轴（M14 收尾 + M15）

| 项 | 内容 |
|---|---|
| 任务 | ① React 时间轴：布局计算、节点卡片、年份轴、缩放/定位；② `TimelineWrapper.vue` 适配：`createRoot` 挂载、props 深度同步、`onSelect` 事件回流、`unmount` 清理（防 StrictMode 双挂载泄漏）；③ 时间轴页面接入 + 节点详情联动；④ 校友留言页；⑤ 校史投稿页（含上传）；⑥ 全站搜索页（结果分类聚合）；⑦ 个人中心（资料/我的留言/我的投稿） |
| 交付物 | `components/react/**`、`components/TimelineWrapper.vue`、`views/client/Timeline|Message|Contribution|Search|Profile.vue` |
| 验收 | 时间轴在 Vue3 路由切换、参数变化、重复进入时无报错、无内存泄漏（多次切换不叠加）；点击节点能回传事件并驱动 Vue 侧详情；前台 8 个页面全部可用 |

### Day 6 · 后台管理全量（M16）

| 项 | 内容 |
|---|---|
| 任务 | ① Dashboard（统计卡片 + CSS 条形图 + 待办入口）；② 内容管理：文章列表/编辑、分类、时间轴列表/编辑、图库；③ 审核中心：留言审核、投稿审核（含审核备注与转草稿）；④ 用户管理（禁用/重置密码/分配角色）；⑤ 角色管理；⑥ 系统配置；⑦ 菜单按角色过滤 + 按钮级 `v-permission` |
| 交付物 | `views/admin/**` 共 12 个页面、`components/common/**`（分页、上传、审核标签、空态）、`components/ImageUploader.vue` |
| 验收 | SUPER_ADMIN 可见全部菜单；CONTENT_ADMIN 不可见用户管理/角色管理/系统配置（菜单隐藏且接口 403）；审核后前台即时生效；文章草稿→发布流转正确 |

### Day 7 · 测试、联调与交付（M17/M18）

| 项 | 内容 |
|---|---|
| 任务 | ① Vitest + c8：工具函数、store、时间轴关键逻辑、审核标签；② JUnit 5 + Mockito（可选）：`JwtUtilsTest`、`AuthServiceImplTest`、`ArticleServiceImplTest`；③ 全链路回归（三角色 × 前台 8 + 后台 7）；④ 打包（`mvn package` + `vite build`）；⑤ 部署说明、接口清单归档、演示脚本与截图 |
| 交付物 | `vitest.config.ts`、`src/__tests__/**`、覆盖率报告、`backend/src/test/**`、可运行 jar + dist、部署与演示文档 |
| 验收 | 前端测试全绿且覆盖率达标（核心 `utils`/`store` ≥ 60%）；后端打包成功；三角色回归用例 100% 通过；演示可在 5 分钟内走完「登录 → 浏览 → 留言/投稿 → 后台审核 → 前台可见」闭环 |

---

## 10. 课程设计核心得分点映射

| 得分点 | 实现模块 | 关键支撑文件 / 可演示证据 |
|---|---|---|
| 选题贴合与业务完整度 | M05–M11、M14、M16 | 前台 8 页 + 后台 7 模块；「投稿 → 审核 → 转文章草稿 → 发布 → 前台展示」完整闭环 |
| 数据库设计规范性 | M01 | `sql/schema.sql`：10 表统一四字段、唯一索引与查询索引、逻辑删除 |
| 分层架构与工程规范 | M02/M03 + M13 | `controller/service/mapper/entity/config/common` 严格分层；统一返回体；`api/` 集中请求；TS strict |
| 权限体系（RBAC + JWT） | M04/M05 + M13 | `SecurityConfig` 三前缀；`@PreAuthorize` 注解校验；路由 `meta.roles` + `v-permission` 双重防护；401/403 现场演示 |
| **跨框架集成（Vue3 + React18）** | M15 | `components/react/**`（纯 React/TSX）+ `TimelineWrapper.vue` 适配层 + 生命周期清理；这是最高辨识度得分点 |
| 全栈 TypeScript | M13/M14/M15/M16 | `tsconfig` strict、`src/types/**` 全量类型、`.tsx` 组件、禁止 any 滥用 |
| 单元测试与覆盖率 | M17 | Vitest + c8 报告；JUnit 5 + Mockito（可选加分） |
| 安全与配置规范 | M03/M04/M12 | BCrypt 存储、JWT 无状态鉴权、敏感配置全环境变量、上传类型/大小校验 |
| 可运行与可部署 | M18 | 一键启动说明、jar + dist、种子数据开箱即用 |
| 文档与答辩表达 | M18 | 本文档 + 接口清单 + 演示脚本 + 架构图 |

---

## 11. 环境变量与配置项

| 变量 | 用途 | 默认（仅开发） |
|---|---|---|
| `SERVER_PORT` | 后端端口 | 8080 |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | MySQL 连接 | localhost / 3306 / school_history |
| `DB_USERNAME` / `DB_PASSWORD` | 数据库账号 | 无默认，必须注入 |
| `JWT_SECRET` | JWT 签名密钥（≥32 位） | 无默认，必须注入 |
| `JWT_EXPIRE_HOURS` | token 有效期 | 24 |
| `UPLOAD_PROVIDER` | 对象存储提供方（`qiniu` / `cos` / `none`） | `none`（未接入时上传返回配置缺失提示） |
| `UPLOAD_MAX_SIZE` / `UPLOAD_MAX_COUNT` | 单文件大小上限（字节）/ 多图单次上限 | 5242880（5MB）/ 9 |
| `QINIU_ACCESS_KEY` / `QINIU_SECRET_KEY` / `QINIU_BUCKET` / `QINIU_DOMAIN` | 七牛云 AK/SK、存储空间、外链域名 | 无默认，必须注入 |
| `QINIU_UPLOAD_URL` | 七牛上传入口（按存储区域调整） | `https://upload.qiniup.com` |
| `COS_SECRET_ID` / `COS_SECRET_KEY` / `COS_BUCKET` / `COS_REGION` / `COS_DOMAIN` | 腾讯云 COS 密钥、存储桶、地域、访问域名 | 除 `COS_REGION`（ap-guangzhou）外无默认，必须注入 |
| `CORS_ORIGINS` | 允许来源 | `http://localhost:5173` |
| `ADMIN_INIT_PASSWORD` | 超管初始密码（种子脚本用） | 无默认，必须注入 |
| `VITE_API_BASE_URL` | 前端接口基址 | `http://localhost:8080` |
| `VITE_UPLOAD_BASE_URL` | 前端图片基址（对象存储外链域名） | 空，随 `QINIU_DOMAIN` / `COS_DOMAIN` 取值 |

---

## 12. 质量与验收标准（DoD）

单个模块完成需同时满足：

1. 接口返回严格符合 `{ code, message, data }`，分页参数为 `pageNum/pageSize`。
2. Controller 每个方法有 `@Operation` 功能说明；Service 核心判断（权限、状态流转、审核、逻辑删除）有中文注释。
3. 无 `any` 滥用；无硬编码密钥、密码、地址。
4. 三角色权限矩阵自测通过（在 Knife4j 与前端页面各验证一次）。
5. 列表页空态、加载态、错误提示三态齐全；表单有必填与长度校验。
6. 不新增 1.1 之外的功能、不新增未约定依赖。
7. 相关单元测试通过（M17 阶段统一补齐）。

---

## 13. 风险与应对

| 风险 | 影响 | 应对 |
|---|---|---|
| React 组件在 Vue 中出现双挂载/内存泄漏（StrictMode、路由缓存） | 时间轴卡顿、事件重复触发 | 适配层统一 `createRoot` + `beforeUnmount` 卸载；props 用 `watch(..., {deep:true})` 同步；开发期固定「重复进出 10 次」验证 |
| 「全站搜索」被误解为全文检索 | 违反禁止项 | 全链路只用 `LIKE`，代码评审时检索关键字确认无全文索引/ES |
| 前后端字段/枚举不一致 | 联调返工 | Day3 末冻结接口 + `types/**` 与 VO 对齐 + 枚举常量集中定义 |
| 审核流状态机实现混乱 | 留言/投稿状态错乱 | 状态仅允许 0→1/2、2→0（重新提交）；Service 内集中校验，非法流转抛业务异常 |
| Day6 后台页面量大 | 挤压测试时间 | 后台复用通用组件（分页、上传、审核标签、表格模板），页面只做配置与列定义 |
| 富文本需求诱惑引入第三方库 | 违反依赖约束、XSS | 按 D4 执行纯文本 + `pre-wrap` 渲染 |
| 部署环境差异 | 答辩现场跑不起来 | 提供 `.env.example` + 种子数据 + 一键启动脚本说明；Day7 完整清库重装验证一次 |

---

## 14. 变更控制

- 本计划的功能清单、技术栈、依赖、文件命名一经确认即为基线。
- 后续任何模块开发任务如与本计划冲突，以**全局规则**优先，其次以本计划为准，并需在当日同步修订本文件对应章节（只允许修订，不允许扩范围）。
- 不允许在开发过程中引入计划外依赖；确有必要时须先提出并获批，再更新本文件「关键决策」表。

---

**计划状态：待确认。确认后从 Day 1（M01 数据库 + 后端骨架）开始执行。**
