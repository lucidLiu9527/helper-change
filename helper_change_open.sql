/*
 Navicat Premium Dump SQL

 Source Server         : localhost
 Source Server Type    : MySQL
 Source Server Version : 80044 (8.0.44)
 Source Host           : localhost:3306
 Source Schema         : helper-change-open

 Target Server Type    : MySQL
 Target Server Version : 80044 (8.0.44)
 File Encoding         : 65001

 Date: 16/06/2026 17:14:52
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for activity_log
-- ----------------------------
DROP TABLE IF EXISTS `activity_log`;
CREATE TABLE `activity_log`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '活动类型',
  `summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '活动摘要',
  `user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '操作者显示名',
  `doc_id` bigint NULL DEFAULT NULL COMMENT '关联文档ID',
  `doc_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '关联文档标题',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_activity_created_at`(`created_at` DESC) USING BTREE,
  INDEX `idx_activity_doc_id`(`doc_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 174 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '协作活动记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of activity_log
-- ----------------------------

-- ----------------------------
-- Table structure for doc_comment
-- ----------------------------
DROP TABLE IF EXISTS `doc_comment`;
CREATE TABLE `doc_comment`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `doc_id` bigint NOT NULL COMMENT '关联文档ID',
  `text` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '批注内容',
  `resolved` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否已解决',
  `user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建人显示名',
  `resolved_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '解决人显示名',
  `resolved_at` datetime NULL DEFAULT NULL COMMENT '解决时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_doc_comment_doc`(`doc_id` ASC, `resolved` ASC, `created_at` DESC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文档批注表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of doc_comment
-- ----------------------------

-- ----------------------------
-- Table structure for doc_snapshot
-- ----------------------------
DROP TABLE IF EXISTS `doc_snapshot`;
CREATE TABLE `doc_snapshot`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `doc_id` bigint NOT NULL COMMENT '关联文档ID',
  `doc_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文档标题快照',
  `label` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '快照标签',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '完整文档内容',
  `content_hash` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '内容SHA-256',
  `content_length` int NOT NULL COMMENT '内容长度',
  `user_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '创建人显示名',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_doc_snapshot_doc`(`doc_id` ASC, `created_at` DESC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文档快照表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of doc_snapshot
-- ----------------------------

-- ----------------------------
-- Table structure for admin_user
-- ----------------------------
DROP TABLE IF EXISTS `admin_user`;
CREATE TABLE `admin_user`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password_hash` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BCrypt 密码哈希',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_admin_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '管理员账号表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of admin_user
-- ----------------------------
INSERT INTO `admin_user` VALUES (1, 'admin', '$2a$10$KNDC6Yx/q0DkKDwxeYi8iOBNXpODs46AJ5cjF5as7SU18HOAAUSo6', '2026-06-15 15:20:02', '2026-06-15 15:20:02');

-- ----------------------------
-- Table structure for ai_model
-- ----------------------------
DROP TABLE IF EXISTS `ai_model`;
CREATE TABLE `ai_model`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `label` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '展示名称',
  `provider_id` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '服务商',
  `model` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '模型名称',
  `base_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'API 地址',
  `api_key_cipher` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '加密后的 API 密钥',
  `api_key_mask` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密钥掩码',
  `context_window` int NULL DEFAULT NULL COMMENT '上下文窗口',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI 模型配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of ai_model
-- ----------------------------

-- ----------------------------
-- Table structure for category
-- ----------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类名称，如\"快速开始\"',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '分类编码/目录名，如 asset, user',
  `parent_id` bigint NULL DEFAULT NULL COMMENT '父分类ID，NULL表示顶级分类',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序序号',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '分类描述',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `updated_at` datetime NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_code`(`code` ASC) USING BTREE,
  INDEX `idx_parent_id`(`parent_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 34 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文档分类表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of category
-- ----------------------------
INSERT INTO `category` VALUES (1, '快速开始', 'quick-start', NULL, 0, NULL, '2026-06-12 09:42:55', '2026-06-12 09:42:55');
INSERT INTO `category` VALUES (2, '功能指南', 'features', NULL, 1, NULL, '2026-06-12 09:42:55', '2026-06-12 09:42:55');
INSERT INTO `category` VALUES (3, '常见问题', 'faq', NULL, 2, NULL, '2026-06-12 09:42:55', '2026-06-12 09:42:55');

-- ----------------------------
-- Table structure for document
-- ----------------------------
DROP TABLE IF EXISTS `document`;
CREATE TABLE `document`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `category_id` bigint NOT NULL COMMENT '所属分类ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档标题',
  `slug` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档标识，对应文件名(不含扩展名)',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT 'Markdown原文内容(含frontmatter)',
  `frontmatter` json NULL COMMENT 'YAML前置元数据，JSON格式存储',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'PUBLISHED' COMMENT '״̬: DRAFT / PUBLISHED',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序序号',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `updated_at` datetime NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_category_slug`(`category_id` ASC, `slug` ASC) USING BTREE,
  INDEX `idx_category_id`(`category_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  CONSTRAINT `fk_document_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 44 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文档表' ROW_FORMAT = Dynamic;

INSERT INTO `document` VALUES (1, 1, '产品简介', 'introduction', '# 产品简介\n\n帮助文档中心是一个开箱即用的企业级帮助文档 CMS：在管理后台维护内容，通过 API 同步生成 VitePress 静态站点。\n\n## 核心特性\n\n- 可视化编辑器：Milkdown 所见即所得编辑 Markdown，支持 AI 辅助写作\n- 分类与文档树：多级分类管理，自动生成站点侧边栏\n- 一键发布：仅发布 PUBLISHED 状态的文档，构建产物为纯静态文件\n- 首页自定义：通过 Vue 单文件组件配置文档站首页\n\n## 适用场景\n\n产品帮助中心、团队知识库、内部操作手册等需要频繁更新并对外发布的文档场景。', NULL, 'PUBLISHED', 1, '2026-06-12 09:42:55', '2026-06-12 09:42:55');
INSERT INTO `document` VALUES (2, 1, '安装部署', 'installation', '# 安装部署\n\n## 环境要求\n\n- JDK 17+ 与 Maven 3.9+\n- Node.js 20+ 与 pnpm\n- MySQL 8（可通过 Docker 启动）\n\n## 快速启动\n\n1. 复制环境变量模板并按需修改：\n\n```bash\ncp .env.example .env\n```\n\n2. 启动数据库并自动导入初始化脚本：\n\n```bash\ndocker compose up mysql -d\n```\n\n3. 启动后端与管理后台：\n\n```bash\nnpm run dev:backend\nnpm run dev:manager\n```\n\n4. 在浏览器打开 `http://localhost:3000` 并使用默认账号登录（见 .env.example），即可开始编辑文档。', NULL, 'PUBLISHED', 2, '2026-06-12 09:42:55', '2026-06-12 09:42:55');
INSERT INTO `document` VALUES (3, 2, '文档管理', 'document-management', '# 文档管理\n\n## 新建文档\n\n在管理后台选择分类，点击新建文档，填写标题与正文后保存草稿或直接发布。\n\n## 编辑与协作\n\n- 支持多人文档评论与协作快照\n- 每次发布前可对比历史版本\n\n## 图片上传\n\n编辑器支持直接粘贴或上传图片，上传后的图片自动归档到文档资源目录，发布时随站点一起构建。', NULL, 'PUBLISHED', 1, '2026-06-12 09:42:55', '2026-06-12 09:42:55');
INSERT INTO `document` VALUES (4, 2, '首页配置', 'homepage', '# 首页配置\n\n文档站首页由 Vue 单文件组件驱动，可在管理后台可视化编辑。\n\n## 配置项\n\n- 站点标题、描述与导航菜单\n- 首页区块内容与图标\n- 日夜主题与搜索开关\n\n保存后重新发布即可生效，无需手动修改站点代码。', NULL, 'PUBLISHED', 2, '2026-06-12 09:42:55', '2026-06-12 09:42:55');
INSERT INTO `document` VALUES (5, 3, '常见问题', 'faq', '# 常见问题\n\n## 后端未启动时能否预览文档站？\n\n可以。同步脚本检测到后端不可用时会自动跳过同步，直接使用本地已有的文档运行 VitePress，便于离线开发与独立部署。\n\n## 如何更换站点图标？\n\n替换 docs/public 下的 logo.svg，或登录管理后台在站点设置中配置图标路径。\n\n## 图片显示异常？\n\n请确认图片路径已被正确归一化为站点相对路径，可参考下方占位图测试：\n\n![](../../assets/demo/placeholder.png)', NULL, 'PUBLISHED', 1, '2026-06-12 09:42:55', '2026-06-12 09:42:55');

-- ----------------------------
-- Records of document
-- ----------------------------

-- ----------------------------
-- Table structure for document_asset
-- ----------------------------
DROP TABLE IF EXISTS `document_asset`;
CREATE TABLE `document_asset`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `document_id` bigint NOT NULL COMMENT '关联文档ID',
  `asset_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '资源类型: IMAGE / VIDEO',
  `file_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '原始文件名',
  `url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '资源URL路径',
  `alt_text` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '替代文本/描述',
  `file_size` bigint NULL DEFAULT NULL COMMENT '文件大小(字节)',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序序号',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `updated_at` datetime NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_document_id`(`document_id` ASC) USING BTREE,
  INDEX `idx_asset_type`(`asset_type` ASC) USING BTREE,
  CONSTRAINT `fk_asset_document` FOREIGN KEY (`document_id`) REFERENCES `document` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 35 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '文档资源表(图片/视频URL)' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of document_asset
-- ----------------------------

-- ----------------------------
-- Table structure for homepage_document
-- ----------------------------
DROP TABLE IF EXISTS `homepage_document`;
CREATE TABLE `homepage_document`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档标题',
  `slug` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文档标识',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '相对路径，从 docs/ 开始',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT 'Markdown内容',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'PUBLISHED' COMMENT '״̬: DRAFT / PUBLISHED',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序序号',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `updated_at` datetime NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_slug`(`slug` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '首屏文档表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of homepage_document
-- ----------------------------

-- ----------------------------
-- Table structure for homepage_file
-- ----------------------------
DROP TABLE IF EXISTS `homepage_file`;
CREATE TABLE `homepage_file`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `file_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件名，如 HomeFeatures.vue',
  `file_path` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '相对路径，从 docs/ 开始',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '文件内容',
  `file_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件类型: VUE / CSS',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '文件描述',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序序号',
  `created_at` datetime NOT NULL COMMENT '创建时间',
  `updated_at` datetime NOT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_file_path`(`file_path` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '首屏模板文件表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of homepage_file
-- ----------------------------

-- ----------------------------
-- Table structure for site_setting
-- ----------------------------
DROP TABLE IF EXISTS `site_setting`;
CREATE TABLE `site_setting`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `setting_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `setting_value` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_setting_key`(`setting_key` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '站点配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of site_setting
-- ----------------------------
INSERT INTO `site_setting` VALUES (1, 'site_icon_svg', '/helper/logo.svg', 'SVG图标路径', '2026-06-12 09:42:55');
INSERT INTO `site_setting` VALUES (2, 'site_description', '开源帮助文档系统，支持在线编辑、协作与静态发布', '站点描述', '2026-06-12 09:42:55');
INSERT INTO `site_setting` VALUES (3, 'site_icon_png', '/helper/logo.svg', 'PNG图标路径', '2026-06-12 09:42:55');
INSERT INTO `site_setting` VALUES (4, 'site_title', '帮助文档中心', '站点标题', '2026-06-12 09:42:55');
INSERT INTO `site_setting` VALUES (5, 'site_nav', '[{\"text\":\"首页\",\"link\":\"/\"},{\"text\":\"文档\",\"link\":\"/guide/quick-start/introduction\"}]', '导航菜单', '2026-06-12 09:42:55');
INSERT INTO `site_setting` VALUES (6, 'site_search', 'true', '搜索功能', '2026-06-12 09:42:55');
INSERT INTO `site_setting` VALUES (7, 'site_dark_mode', 'true', '日夜主题切换', '2026-06-12 09:42:55');

SET FOREIGN_KEY_CHECKS = 1;
