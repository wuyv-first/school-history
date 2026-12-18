-- =====================================================================================
-- 校史 Web 网站 · 数据库初始化脚本 (schema.sql)
-- -------------------------------------------------------------------------------------
-- 数据库      : school_history
-- 适用版本    : MySQL 8.0.x
-- 字符集      : utf8mb4 / utf8mb4_general_ci
-- 存储引擎    : InnoDB
-- 脚本特性    : 可重复执行（先 DROP 后 CREATE），无外键约束（以索引 + 逻辑删除保证一致性）
-- 命名规范    : 表名、字段名全小写下划线；主键统一 id；公共四字段
--               id / create_time / update_time / is_deleted
-- 逻辑删除    : is_deleted = 0 正常，1 已删除；业务代码只做 UPDATE，不做物理删除
-- 生成日期    : 2026-12-15
-- -------------------------------------------------------------------------------------
-- 【表清单】共 15 张（需求文字写「12 张」，但逐项列出的表名为 14 个，本脚本按列出的 14 个建表；
-- 另按「系统配置」菜单补充 sys_config 一张）
--   权限体系(5) : sys_user、sys_role、sys_permission、sys_user_role、sys_role_permission
--   内容业务(6) : category、article、history_event、photo_album、photo、banner
--   互动业务(3) : message、user_collection、contribution
--   系统配置(1) : sys_config
-- -------------------------------------------------------------------------------------
-- 【文字版 ER 说明】
--
--   一、权限体系（RBAC）
--     sys_user  1 ──── n  sys_user_role  n ──── 1  sys_role
--     sys_role  1 ──── n  sys_role_permission  n ──── 1  sys_permission
--     sys_permission 自关联：parent_id（0 表示顶级），perm_type 1-目录 / 2-菜单 / 3-按钮
--     说明：用户与角色多对多、角色与权限多对多，构成标准 RBAC；
--           权限表同时承担「后台菜单数据源」职责（path/component/icon 驱动前端菜单渲染）。
--
--   二、内容业务
--     category      1 ──── n  article          （article.category_id）
--     photo_album   1 ──── n  photo            （photo.album_id）
--     history_event、banner 为独立主表，无外键关联。
--     说明：内容侧仅由 CONTENT_ADMIN / SUPER_ADMIN 维护，前台只读。
--
--   三、互动业务
--     sys_user 1 ──── n  message          （message.user_id 留言人；message.auditor_id 审核人）
--     sys_user 1 ──── n  contribution     （contribution.user_id 投稿人；auditor_id 审核人）
--     sys_user 1 ──── n  user_collection  （user_id 收藏人）
--     user_collection 多态关联：target_type + target_id → article / photo / history_event
--     contribution 1 ──── 0..1 article    （审核通过转文章后回写 article_id）
--
--   四、关系汇总（箭头 = 多对一）
--     sys_user_role.user_id          → sys_user.id
--     sys_user_role.role_id          → sys_role.id
--     sys_role_permission.role_id    → sys_role.id
--     sys_role_permission.permission_id → sys_permission.id
--     sys_permission.parent_id       → sys_permission.id
--     article.category_id            → category.id
--     photo.album_id                 → photo_album.id
--     message.user_id                → sys_user.id
--     message.auditor_id             → sys_user.id
--     contribution.user_id           → sys_user.id
--     contribution.auditor_id        → sys_user.id
--     contribution.article_id        → article.id
--     user_collection.user_id        → sys_user.id
--     user_collection.target_id      → 多态（article.id / photo.id / history_event.id）
--
--   五、状态字段统一约定
--     status          : 1-启用/发布/展示，0-禁用/草稿/隐藏
--     audit_status    : 0-待审核，1-审核通过，2-审核驳回
--     is_deleted      : 0-正常，1-已删除（逻辑删除）
--
-- 【执行方式】
--   mysql -u root -p < schema.sql
--   或在 Navicat / DataGrip 中整段执行。
-- -------------------------------------------------------------------------------------
-- 【系统配置】
--   「系统配置」后台菜单（权限 ID 47/48）依赖 sys_config 表，本脚本已补充该表，
--   并初始化站点名称、站点简介、联系电话、联系邮箱、校址、备案号 6 项配置。
-- =====================================================================================

SET NAMES utf8mb4;

-- =====================================================================================
-- 0. 创建数据库
-- =====================================================================================
CREATE DATABASE IF NOT EXISTS `school_history`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `school_history`;

-- 可重复执行：按依赖反向顺序清理
DROP TABLE IF EXISTS `contribution`;
DROP TABLE IF EXISTS `user_collection`;
DROP TABLE IF EXISTS `message`;
DROP TABLE IF EXISTS `banner`;
DROP TABLE IF EXISTS `photo`;
DROP TABLE IF EXISTS `photo_album`;
DROP TABLE IF EXISTS `history_event`;
DROP TABLE IF EXISTS `article`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `sys_config`;
DROP TABLE IF EXISTS `sys_role_permission`;
DROP TABLE IF EXISTS `sys_user_role`;
DROP TABLE IF EXISTS `sys_permission`;
DROP TABLE IF EXISTS `sys_role`;
DROP TABLE IF EXISTS `sys_user`;


-- =====================================================================================
-- 一、权限体系
-- =====================================================================================

-- 1.1 用户表
CREATE TABLE `sys_user`
(
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username`        VARCHAR(50)  NOT NULL COMMENT '登录用户名（唯一）',
    `password`        VARCHAR(100) NOT NULL COMMENT '登录密码（BCrypt 加密，禁止明文）',
    `nickname`        VARCHAR(50)  NOT NULL COMMENT '昵称/显示名',
    `email`           VARCHAR(100)          DEFAULT NULL COMMENT '邮箱',
    `phone`           VARCHAR(20)           DEFAULT NULL COMMENT '手机号',
    `avatar`          VARCHAR(255)          DEFAULT NULL COMMENT '头像URL',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-正常 0-禁用',
    `last_login_time` DATETIME              DEFAULT NULL COMMENT '最后登录时间',
    `remark`          VARCHAR(255)          DEFAULT NULL COMMENT '备注',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`) COMMENT '用户名唯一',
    KEY `idx_phone` (`phone`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户表';

-- 1.2 角色表
CREATE TABLE `sys_role`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `role_code`   VARCHAR(50) NOT NULL COMMENT '角色编码：SUPER_ADMIN-超级管理员 CONTENT_ADMIN-内容管理员 USER-普通用户',
    `role_name`   VARCHAR(50) NOT NULL COMMENT '角色名称',
    `description` VARCHAR(255)         DEFAULT NULL COMMENT '角色描述',
    `sort`        INT         NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用 0-禁用',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`role_code`) COMMENT '角色编码唯一',
    KEY `idx_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='角色表';

-- 1.3 权限表（目录 / 菜单 / 按钮三合一，兼作后台菜单数据源）
CREATE TABLE `sys_permission`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `parent_id`   BIGINT      NOT NULL DEFAULT 0 COMMENT '父级权限ID，0表示顶级',
    `perm_name`   VARCHAR(50) NOT NULL COMMENT '权限名称（菜单名称）',
    `perm_code`   VARCHAR(100) NOT NULL COMMENT '权限标识，如 admin:article:list',
    `perm_type`   TINYINT     NOT NULL DEFAULT 2 COMMENT '权限类型：1-目录 2-菜单 3-按钮',
    `path`        VARCHAR(200)         DEFAULT NULL COMMENT '前端路由路径',
    `component`   VARCHAR(200)         DEFAULT NULL COMMENT '前端组件路径',
    `icon`        VARCHAR(100)         DEFAULT NULL COMMENT '菜单图标',
    `sort`        INT         NOT NULL DEFAULT 0 COMMENT '同级排序值（升序）',
    `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1-启用 0-禁用',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_perm_code` (`perm_code`) COMMENT '权限标识唯一',
    KEY `idx_parent_id` (`parent_id`) COMMENT '父级查询',
    KEY `idx_perm_type` (`perm_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='权限表（含后台菜单）';

-- 1.4 用户-角色关联表
CREATE TABLE `sys_user_role`
(
    `id`          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`     BIGINT   NOT NULL COMMENT '用户ID，关联 sys_user.id',
    `role_id`     BIGINT   NOT NULL COMMENT '角色ID，关联 sys_role.id',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`) COMMENT '同一用户同一角色仅一条',
    KEY `idx_role_id` (`role_id`) COMMENT '按角色反查用户'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户角色关联表';

-- 1.5 角色-权限关联表
CREATE TABLE `sys_role_permission`
(
    `id`            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `role_id`       BIGINT   NOT NULL COMMENT '角色ID，关联 sys_role.id',
    `permission_id` BIGINT   NOT NULL COMMENT '权限ID，关联 sys_permission.id',
    `create_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`    TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`) COMMENT '同一角色同一权限仅一条',
    KEY `idx_permission_id` (`permission_id`) COMMENT '按权限反查角色'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='角色权限关联表';


-- =====================================================================================
-- 二、内容业务
-- =====================================================================================

-- 2.1 文章分类表
CREATE TABLE `category`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name`        VARCHAR(50)  NOT NULL COMMENT '分类名称（唯一）',
    `description` VARCHAR(255)          DEFAULT NULL COMMENT '分类描述',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-启用 0-停用',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`) COMMENT '分类名称唯一',
    KEY `idx_sort` (`sort`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='文章分类表';

-- 2.2 文章资讯表
CREATE TABLE `article`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `title`        VARCHAR(150) NOT NULL COMMENT '文章标题',
    `category_id`  BIGINT       NOT NULL COMMENT '分类ID，关联 category.id',
    `cover_url`    VARCHAR(255)          DEFAULT NULL COMMENT '封面图URL',
    `summary`      VARCHAR(500)          DEFAULT NULL COMMENT '摘要（列表展示）',
    `content`      TEXT COMMENT '正文内容（纯文本，前端按换行渲染）',
    `author`       VARCHAR(50)           DEFAULT NULL COMMENT '作者/来源',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0-草稿 1-已发布',
    `view_count`   INT          NOT NULL DEFAULT 0 COMMENT '浏览次数',
    `is_top`       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶：1-是 0-否',
    `publish_time` DATETIME              DEFAULT NULL COMMENT '发布时间',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_category_id` (`category_id`) COMMENT '按分类查询',
    KEY `idx_status` (`status`) COMMENT '按发布状态过滤',
    KEY `idx_is_top` (`is_top`) COMMENT '置顶排序',
    KEY `idx_publish_time` (`publish_time`) COMMENT '发布时间倒序',
    KEY `idx_title` (`title`) COMMENT '标题检索（LIKE 前缀匹配）'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='文章资讯表';

-- 2.3 校史时间轴事件表
CREATE TABLE `history_event`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `year`        SMALLINT     NOT NULL COMMENT '事件发生年份，如 1958',
    `month`       TINYINT               DEFAULT NULL COMMENT '事件发生月份 1-12，可为空',
    `title`       VARCHAR(150) NOT NULL COMMENT '事件标题',
    `description` TEXT COMMENT '事件详细描述',
    `image_url`   VARCHAR(255)          DEFAULT NULL COMMENT '事件配图URL',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '同年份内排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-展示 0-隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_year_month` (`year`, `month`) COMMENT '按时间轴排序查询',
    KEY `idx_status` (`status`),
    KEY `idx_title` (`title`) COMMENT '标题检索'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='校史时间轴事件表';

-- 2.4 相册表（图库分组）
CREATE TABLE `photo_album`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `name`        VARCHAR(100) NOT NULL COMMENT '相册名称',
    `cover_url`   VARCHAR(255)          DEFAULT NULL COMMENT '相册封面图URL',
    `description` VARCHAR(500)          DEFAULT NULL COMMENT '相册描述',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-展示 0-隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_name` (`name`),
    KEY `idx_status_sort` (`status`, `sort`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='相册表';

-- 2.5 图片表（影像图库明细）
CREATE TABLE `photo`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `album_id`    BIGINT       NOT NULL COMMENT '相册ID，关联 photo_album.id',
    `title`       VARCHAR(150)          DEFAULT NULL COMMENT '图片标题',
    `image_url`   VARCHAR(255) NOT NULL COMMENT '图片URL',
    `description` VARCHAR(500)          DEFAULT NULL COMMENT '图片说明',
    `shoot_year`  SMALLINT              DEFAULT NULL COMMENT '拍摄年份',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '相册内排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-展示 0-隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_album_id` (`album_id`) COMMENT '按相册查询图片',
    KEY `idx_shoot_year` (`shoot_year`),
    KEY `idx_title` (`title`) COMMENT '标题检索',
    KEY `idx_status_sort` (`status`, `sort`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='图片表';

-- 2.6 首页轮播图表
CREATE TABLE `banner`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `title`       VARCHAR(100) NOT NULL COMMENT '轮播标题',
    `image_url`   VARCHAR(255) NOT NULL COMMENT '轮播图片URL',
    `link_url`    VARCHAR(255)          DEFAULT NULL COMMENT '跳转链接（可为前端路由）',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序值（升序）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1-展示 0-隐藏',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_status_sort` (`status`, `sort`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='首页轮播图表';


-- =====================================================================================
-- 三、系统配置
-- =====================================================================================

-- 3.1 系统配置表（键值对，is_public=1 的配置对前台公开）
CREATE TABLE `sys_config`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `config_key`   VARCHAR(50)  NOT NULL COMMENT '配置键，如 siteName',
    `config_value` VARCHAR(500)          DEFAULT NULL COMMENT '配置值',
    `description`  VARCHAR(255)          DEFAULT NULL COMMENT '配置项说明',
    `is_public`    TINYINT      NOT NULL DEFAULT 1 COMMENT '是否对前台公开：1-公开 0-仅后台',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`) COMMENT '配置键唯一',
    KEY `idx_is_public` (`is_public`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='系统配置表';


-- =====================================================================================
-- 四、互动业务
-- =====================================================================================

-- 3.1 校友留言表
CREATE TABLE `message`
(
    `id`           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`      BIGINT        NOT NULL COMMENT '留言用户ID，关联 sys_user.id',
    `content`      VARCHAR(1000) NOT NULL COMMENT '留言内容',
    `audit_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '审核状态：0-待审核 1-通过 2-驳回',
    `audit_remark` VARCHAR(255)           DEFAULT NULL COMMENT '审核备注（驳回原因）',
    `auditor_id`   BIGINT                 DEFAULT NULL COMMENT '审核人ID，关联 sys_user.id',
    `audit_time`   DATETIME               DEFAULT NULL COMMENT '审核时间',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`   TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`) COMMENT '我的留言查询',
    KEY `idx_audit_status` (`audit_status`) COMMENT '审核列表过滤',
    KEY `idx_create_time` (`create_time`) COMMENT '前台按时间倒序'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='校友留言表';

-- 3.2 用户收藏表（多态关联：文章 / 图片 / 时间轴事件）
CREATE TABLE `user_collection`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`     BIGINT      NOT NULL COMMENT '收藏用户ID，关联 sys_user.id',
    `target_type` VARCHAR(20) NOT NULL COMMENT '收藏目标类型：ARTICLE-文章 PHOTO-图片 EVENT-时间轴事件',
    `target_id`   BIGINT      NOT NULL COMMENT '收藏目标ID（按 target_type 解释）',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`  TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除（取消收藏）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_target` (`user_id`, `target_type`, `target_id`) COMMENT '同一用户对同一对象仅一条；再次收藏复用该行并置 is_deleted=0',
    KEY `idx_target` (`target_type`, `target_id`) COMMENT '按目标反查收藏数'
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='用户收藏表';

-- 3.3 校史投稿表
CREATE TABLE `contribution`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id`      BIGINT       NOT NULL COMMENT '投稿用户ID，关联 sys_user.id',
    `title`        VARCHAR(150) NOT NULL COMMENT '投稿标题',
    `content`      TEXT         NOT NULL COMMENT '投稿正文',
    `contact`      VARCHAR(100)          DEFAULT NULL COMMENT '联系方式（便于核实）',
    `attach_url`   VARCHAR(255)          DEFAULT NULL COMMENT '附件/图片URL',
    `audit_status` TINYINT      NOT NULL DEFAULT 0 COMMENT '审核状态：0-待审核 1-通过 2-驳回',
    `audit_remark` VARCHAR(255)          DEFAULT NULL COMMENT '审核备注（驳回原因）',
    `auditor_id`   BIGINT                DEFAULT NULL COMMENT '审核人ID，关联 sys_user.id',
    `audit_time`   DATETIME              DEFAULT NULL COMMENT '审核时间',
    `article_id`   BIGINT                DEFAULT NULL COMMENT '审核通过转为文章后的文章ID，关联 article.id',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`   TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`) COMMENT '我的投稿查询',
    KEY `idx_audit_status` (`audit_status`) COMMENT '审核列表过滤',
    KEY `idx_article_id` (`article_id`) COMMENT '投稿转文章溯源',
    KEY `idx_create_time` (`create_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT ='校史投稿表';


-- =====================================================================================
-- 五、初始化数据
-- =====================================================================================

-- ------------------------------------------------------------------
-- 5.1 基础角色（3 条）
-- ------------------------------------------------------------------
INSERT INTO `sys_role` (`id`, `role_code`, `role_name`, `description`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'SUPER_ADMIN', '超级管理员', '拥有系统全部权限，可管理用户、角色、权限与所有内容', 1, 1, NOW(), NOW(), 0),
       (2, 'CONTENT_ADMIN', '内容管理员', '负责内容管理与留言/投稿审核，不含用户与角色管理', 2, 1, NOW(), NOW(), 0),
       (3, 'USER', '普通用户', '前台注册用户，可留言、投稿、收藏与维护个人资料', 3, 1, NOW(), NOW(), 0);

-- ------------------------------------------------------------------
-- 5.2 超级管理员账号
--     用户名：admin
--     明  码：123456
--     密  码：BCrypt（cost=10，$2a$ 版本），已本地实测通过 BCryptPasswordEncoder 校验
--     注意：该密码仅用于课程设计演示，生产环境必须通过环境变量注入并首次登录强制修改
-- ------------------------------------------------------------------
INSERT INTO `sys_user` (`id`, `username`, `password`, `nickname`, `email`, `phone`, `avatar`, `status`, `remark`,
                        `create_time`, `update_time`, `is_deleted`)
VALUES (1, 'admin', '$2a$10$xFRIMOOkMVRBfu0CNW4.Tuko0DQpXaxOQqszgpGjeRSf880L2.n0y', '超级管理员',
        'admin@school.edu.cn', NULL, NULL, 1, '系统内置超级管理员账号，密码 123456', NOW(), NOW(), 0);

-- 用户 → 角色：admin 绑定 SUPER_ADMIN
INSERT INTO `sys_user_role` (`id`, `user_id`, `role_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, 1, NOW(), NOW(), 0);

-- ------------------------------------------------------------------
-- 5.3 后台菜单与权限基础数据
--     perm_type：1-目录  2-菜单  3-按钮
--     层级：数据概览 / 内容管理 / 审核中心 / 系统管理
-- ------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`, `component`, `icon`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES
-- 数据概览
(1, 0, '数据概览', 'admin:dashboard:view', 2, '/admin/dashboard', 'admin/Dashboard', 'Odometer', 1, 1, NOW(), NOW(), 0),
-- 内容管理（目录）
(2, 0, '内容管理', 'admin:content:view', 1, '/admin/content', NULL, 'Document', 2, 1, NOW(), NOW(), 0),
(3, 2, '文章管理', 'admin:article:list', 2, '/admin/content/article', 'admin/content/ArticleList', 'Tickets', 1, 1, NOW(), NOW(), 0),
(4, 3, '文章新增', 'admin:article:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(5, 3, '文章编辑', 'admin:article:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(6, 3, '文章删除', 'admin:article:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(7, 3, '文章发布/下架', 'admin:article:publish', 3, NULL, NULL, NULL, 4, 1, NOW(), NOW(), 0),
(8, 2, '分类管理', 'admin:category:list', 2, '/admin/content/category', 'admin/content/CategoryList', 'CollectionTag', 2, 1, NOW(), NOW(), 0),
(9, 8, '分类新增', 'admin:category:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(10, 8, '分类编辑', 'admin:category:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(11, 8, '分类删除', 'admin:category:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(12, 2, '时间轴管理', 'admin:event:list', 2, '/admin/content/history-event', 'admin/content/TimelineList', 'Clock', 3, 1, NOW(), NOW(), 0),
(13, 12, '时间轴新增', 'admin:event:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(14, 12, '时间轴编辑', 'admin:event:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(15, 12, '时间轴删除', 'admin:event:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(16, 2, '图库管理', 'admin:album:list', 2, '/admin/content/album', 'admin/content/GalleryList', 'Picture', 4, 1, NOW(), NOW(), 0),
(17, 16, '相册新增', 'admin:album:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(18, 16, '相册编辑', 'admin:album:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(19, 16, '相册删除', 'admin:album:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(20, 2, '轮播图管理', 'admin:banner:list', 2, '/admin/content/banner', 'admin/content/BannerList', 'PictureFilled', 5, 1, NOW(), NOW(), 0),
(21, 20, '轮播图新增', 'admin:banner:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(22, 20, '轮播图编辑', 'admin:banner:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(23, 20, '轮播图删除', 'admin:banner:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
-- 审核中心（目录）
(24, 0, '审核中心', 'admin:audit:view', 1, '/admin/audit', NULL, 'Stamp', 3, 1, NOW(), NOW(), 0),
(25, 24, '留言审核', 'admin:message:list', 2, '/admin/audit/message', 'admin/audit/MessageAudit', 'ChatDotRound', 1, 1, NOW(), NOW(), 0),
(26, 25, '留言审核操作', 'admin:message:audit', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(27, 25, '留言删除', 'admin:message:delete', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(28, 24, '投稿审核', 'admin:contribution:list', 2, '/admin/audit/contribution', 'admin/audit/ContributionAudit', 'EditPen', 2, 1, NOW(), NOW(), 0),
(29, 28, '投稿审核操作', 'admin:contribution:audit', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(30, 28, '投稿删除', 'admin:contribution:delete', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
-- 系统管理（目录）
(31, 0, '系统管理', 'admin:system:view', 1, '/admin/system', NULL, 'Setting', 4, 1, NOW(), NOW(), 0),
(32, 31, '用户管理', 'admin:user:list', 2, '/admin/system/user', 'admin/system/UserList', 'User', 1, 1, NOW(), NOW(), 0),
(33, 32, '用户新增', 'admin:user:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(34, 32, '用户编辑', 'admin:user:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(35, 32, '用户删除', 'admin:user:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(36, 32, '重置密码', 'admin:user:reset-password', 3, NULL, NULL, NULL, 4, 1, NOW(), NOW(), 0),
(37, 32, '分配角色', 'admin:user:assign-role', 3, NULL, NULL, NULL, 5, 1, NOW(), NOW(), 0),
(38, 31, '角色管理', 'admin:role:list', 2, '/admin/system/role', 'admin/system/RoleList', 'Avatar', 2, 1, NOW(), NOW(), 0),
(39, 38, '角色新增', 'admin:role:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(40, 38, '角色编辑', 'admin:role:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(41, 38, '角色删除', 'admin:role:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(42, 38, '分配权限', 'admin:role:assign-permission', 3, NULL, NULL, NULL, 4, 1, NOW(), NOW(), 0),
(43, 31, '权限管理', 'admin:permission:list', 2, '/admin/system/permission', 'admin/system/PermissionList', 'Key', 3, 1, NOW(), NOW(), 0),
(44, 43, '权限新增', 'admin:permission:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(45, 43, '权限编辑', 'admin:permission:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(46, 43, '权限删除', 'admin:permission:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0),
(47, 31, '系统配置', 'admin:config:view', 2, '/admin/system/config', 'admin/system/ConfigForm', 'Tools', 4, 1, NOW(), NOW(), 0),
(48, 47, '配置保存', 'admin:config:edit', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
-- 照片管理（内容管理下的二级菜单，补充「照片管理」页面入口）
(49, 2, '照片管理', 'admin:photo:list', 2, '/admin/content/photo', 'admin/content/PhotoList', 'Picture', 6, 1, NOW(), NOW(), 0),
(50, 49, '照片新增', 'admin:photo:add', 3, NULL, NULL, NULL, 1, 1, NOW(), NOW(), 0),
(51, 49, '照片编辑', 'admin:photo:edit', 3, NULL, NULL, NULL, 2, 1, NOW(), NOW(), 0),
(52, 49, '照片删除', 'admin:photo:delete', 3, NULL, NULL, NULL, 3, 1, NOW(), NOW(), 0);

-- ------------------------------------------------------------------
-- 5.4 角色 - 权限绑定
--     SUPER_ADMIN  ：全部权限
--     CONTENT_ADMIN：数据概览 + 内容管理全部（含照片管理）+ 审核（留言/投稿审核操作），
--                    不含「留言删除(27)」「投稿删除(30)」，删除类操作仅超级管理员可做
--     USER         ：不绑定后台权限（前台 /api/user/** 仅要求登录 + USER 角色）
-- ------------------------------------------------------------------
INSERT INTO `sys_role_permission` (`role_id`, `permission_id`, `create_time`, `update_time`, `is_deleted`)
SELECT 1, `id`, NOW(), NOW(), 0
FROM `sys_permission`
WHERE `is_deleted` = 0;

INSERT INTO `sys_role_permission` (`role_id`, `permission_id`, `create_time`, `update_time`, `is_deleted`)
SELECT 2, `id`, NOW(), NOW(), 0
FROM `sys_permission`
WHERE `is_deleted` = 0
  AND ((`id` BETWEEN 1 AND 26 AND `id` <> 27) OR `id` IN (28, 29) OR `id` BETWEEN 49 AND 52);


-- ------------------------------------------------------------------
-- 5.5 系统配置初始值（后台「系统配置」页面可修改，保存后前台同步生效）
-- ------------------------------------------------------------------
INSERT INTO `sys_config` (`config_key`, `config_value`, `description`, `is_public`, `create_time`, `update_time`, `is_deleted`)
VALUES ('siteName', '校史馆', '站点名称，用于页头与浏览器标题', 1, NOW(), NOW(), 0),
       ('siteIntro', '记录学校发展历程，珍藏一代代人的校园记忆。', '站点简介，用于首页与页脚', 1, NOW(), NOW(), 0),
       ('contactPhone', '010-00000000', '联系电话，用于页脚', 1, NOW(), NOW(), 0),
       ('contactEmail', 'history@school.edu.cn', '联系邮箱，用于页脚', 1, NOW(), NOW(), 0),
       ('address', '北京市某某区某某路 1 号', '校址，用于页脚', 1, NOW(), NOW(), 0),
       ('icpNumber', '京ICP备00000000号', '备案号，用于页脚', 1, NOW(), NOW(), 0);


-- =====================================================================================
-- 六、可选演示数据（便于答辩演示，可整段删除，不影响表结构与权限）
-- =====================================================================================

INSERT INTO `category` (`id`, `name`, `description`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, '校史沿革', '学校创建、合并、更名等发展历程', 1, 1, NOW(), NOW(), 0),
       (2, '校园记忆', '校园风貌、老照片背后的故事', 2, 1, NOW(), NOW(), 0),
       (3, '校友风采', '优秀校友事迹与访谈', 3, 1, NOW(), NOW(), 0);

INSERT INTO `article` (`id`, `title`, `category_id`, `cover_url`, `summary`, `content`, `author`, `status`, `view_count`, `is_top`, `publish_time`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, '建校初期：从三间平房到完整校区', 1, '/uploads/demo/cover-1.jpg',
        '1958 年秋，学校在城郊三间平房中开学，首批学生 126 人。',
        '1958 年秋，学校在城郊三间平房中开学，首批学生 126 人。\n此后二十年间，学校先后建成教学楼、实验楼与图书馆，形成今日校区格局。',
        '校史办', 1, 0, 1, NOW(), NOW(), NOW(), 0),
       (2, '老照片里的运动会', 2, '/uploads/demo/cover-2.jpg',
        '一组摄于上世纪八十年代的运动会照片，记录了几代人的青春。',
        '一组摄于上世纪八十年代的运动会照片，记录了几代人的青春。\n照片由 1985 届校友捐赠，现藏于校史馆。',
        '校史馆', 1, 0, 0, NOW(), NOW(), NOW(), 0),
       (3, '杰出校友访谈：扎根西部的十年', 3, '/uploads/demo/cover-3.jpg',
        '1998 届校友李明分享他在西部基层工作的十年经历。',
        '1998 届校友李明分享他在西部基层工作的十年经历。\n他说：母校教给我的，是踏实做事的习惯。',
        '宣传部', 0, 0, 0, NULL, NOW(), NOW(), 0);

INSERT INTO `history_event` (`id`, `year`, `month`, `title`, `description`, `image_url`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1958, 9, '学校创建', '经批准正式建校，首批招生 126 人。', '/uploads/demo/event-1958.jpg', 1, 1, NOW(), NOW(), 0),
       (2, 1978, 9, '恢复高考后首批招生', '恢复高考后首批本科生入学，办学规模逐步扩大。', NULL, 2, 1, NOW(), NOW(), 0),
       (3, 1998, 6, '四十周年校庆', '举行建校四十周年庆典，校友返校逾两千人。', '/uploads/demo/event-1998.jpg', 3, 1, NOW(), NOW(), 0),
       (4, 2008, 5, '新校区启用', '新校区一期工程竣工并投入使用。', '/uploads/demo/event-2008.jpg', 4, 1, NOW(), NOW(), 0),
       (5, 2018, 10, '六十周年校庆', '建校六十周年，校史馆同期开馆。', NULL, 5, 1, NOW(), NOW(), 0);

INSERT INTO `photo_album` (`id`, `name`, `cover_url`, `description`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, '校园风貌', '/uploads/demo/album-1.jpg', '不同年代的校园景观照片', 1, 1, NOW(), NOW(), 0);

INSERT INTO `photo` (`id`, `album_id`, `title`, `image_url`, `description`, `shoot_year`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, '六十年代校门', '/uploads/demo/photo-1.jpg', '建校初期的校门', 1962, 1, 1, NOW(), NOW(), 0),
       (2, 1, '八十年代教学楼', '/uploads/demo/photo-2.jpg', '八十年代的主教学楼', 1984, 2, 1, NOW(), NOW(), 0),
       (3, 1, '今日校园', '/uploads/demo/photo-3.jpg', '新校区全景', 2020, 3, 1, NOW(), NOW(), 0);

INSERT INTO `banner` (`id`, `title`, `image_url`, `link_url`, `sort`, `status`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, '校史馆开馆', '/uploads/demo/banner-1.jpg', '/timeline', 1, 1, NOW(), NOW(), 0);

INSERT INTO `message` (`id`, `user_id`, `content`, `audit_status`, `audit_remark`, `auditor_id`, `audit_time`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, '祝母校越来越好，愿校史馆越办越精彩。', 1, NULL, 1, NOW(), NOW(), NOW(), 0),
       (2, 1, '希望能补充更多八十年代的校园照片。', 0, NULL, NULL, NULL, NOW(), NOW(), 0);

INSERT INTO `contribution` (`id`, `user_id`, `title`, `content`, `contact`, `attach_url`, `audit_status`, `audit_remark`, `auditor_id`, `audit_time`, `article_id`, `create_time`, `update_time`, `is_deleted`)
VALUES (1, 1, '回忆八十年代的图书馆', '那年图书馆刚建成，木桌上总是坐满了人……', '13800000000', NULL, 0, NULL, NULL, NULL, NULL, NOW(), NOW(), 0);


-- =====================================================================================
-- 七、初始化结果校验（只读，可直接执行）
-- =====================================================================================

-- 7.1 表数量应为 15
SELECT COUNT(*) AS table_count
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'school_history'
  AND TABLE_TYPE = 'BASE TABLE';

-- 7.2 管理员账号与角色绑定（应返回 1 行：admin / SUPER_ADMIN）
SELECT u.`id`, u.`username`, u.`nickname`, u.`status`, r.`role_code`, ur.`is_deleted` AS relation_deleted
FROM `sys_user` u
         JOIN `sys_user_role` ur ON ur.`user_id` = u.`id` AND ur.`is_deleted` = 0
         JOIN `sys_role` r ON r.`id` = ur.`role_id` AND r.`is_deleted` = 0
WHERE u.`username` = 'admin'
  AND u.`is_deleted` = 0;

-- 7.3 角色 / 权限 / 绑定数量校验：角色 3、权限 52、SUPER_ADMIN 52、CONTENT_ADMIN 32
SELECT (SELECT COUNT(*) FROM `sys_role` WHERE `is_deleted` = 0)             AS role_total,
       (SELECT COUNT(*) FROM `sys_permission` WHERE `is_deleted` = 0)       AS permission_total,
       (SELECT COUNT(*) FROM `sys_role_permission` WHERE `role_id` = 1 AND `is_deleted` = 0) AS super_admin_perm,
       (SELECT COUNT(*) FROM `sys_role_permission` WHERE `role_id` = 2 AND `is_deleted` = 0) AS content_admin_perm;

-- 7.4 后台菜单树（一级目录/菜单，便于核对前端菜单）
SELECT `id`, `parent_id`, `perm_name`, `perm_code`, `perm_type`, `path`
FROM `sys_permission`
WHERE `is_deleted` = 0
  AND `parent_id` = 0
ORDER BY `sort`;

-- =====================================================================================
-- 脚本结束
-- =====================================================================================
