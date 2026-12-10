# 帮助文档中心 (helper-change)

开箱即用的企业级帮助文档 CMS：在管理后台维护内容，通过 API 同步生成 VitePress 静态站点。

## 功能特性

- **可视化编辑**：Milkdown 所见即所得编辑 Markdown，支持 AI 辅助写作与差异评审
- **分类与文档树**：多级分类管理，站点侧边栏按分类自动生成
- **首屏可维护**：首页区块以 Vue 单文件组件维护；法律页等独立页面按分类归档，页脚动态渲染
- **一键发布**：仅发布 `PUBLISHED` 状态的文档，构建日志实时透传、构建历史持久化
- **站点预览**：后端托管最近一次构建产物，管理端弹窗内完成构建进度与预览跳转
- **离线友好**：后端未启动时同步自动跳过，文档站可独立运行；侧边栏自动回退为本地目录扫描

## 架构

| 模块 | 说明 | 技术栈 | 端口 |
|------|------|--------|------|
| `src/` | 后端 API | Spring Boot 3 / MyBatis-Flex / MySQL 8 | 8080 |
| `helper-manager/` | 管理后台 | Vue 3 / Pinia / Milkdown / Tailwind | 3000 |
| `helper/` | 文档站点 | VitePress / Vue 3 | 5175 |

## 快速开始

### 环境要求

- JDK 17+ 与 Maven 3.9+
- Node.js 20+ 与 pnpm
- MySQL 8（或直接使用 Docker）

### Docker 一键启动（MySQL + 后端）

```bash
mvn -DskipTests package
cp .env.example .env      # 必填：设置管理员口令与密钥（compose 中这些配置项不可为空）
docker compose up -d --build
```

首次启动自动创建数据库 `helper-change-open` 并导入种子数据（表结构 + 演示文档）；管理员账号按 `.env` 中的 `ADMIN_USERNAME` / `ADMIN_PASSWORD` 在首次启动时创建。构建产物托管在 http://localhost:8080/helper/。

### 本地开发

```bash
# 1. 环境变量
cp .env.example .env

# 2. 数据库（首次启动自动导入根目录 helper_change_open.sql）
docker compose up mysql -d

# 3. 后端
npm run dev:backend

# 4. 管理后台
npm run dev:manager

# 5. 文档站
npm run dev:docs
```

访问 http://localhost:3000 登录管理后台。管理员账号按 `.env` 中的 `ADMIN_USERNAME` / `ADMIN_PASSWORD` 在首次启动时创建（本地开发默认 `admin` / `admin123`，生产环境务必修改；生产 profile 下使用默认弱口令将拒绝启动）。

> 文档站可以脱离后端独立启动：同步脚本检测到后端不可用时自动跳过，侧边栏回退为扫描本地 `docs/guide/` 目录。

## 目录结构

```
helper-change/
├── src/                    # Spring Boot 后端（controller/service/entity/mapper）
├── helper-manager/         # Vue 3 管理后台
│   └── src/components/     # 编辑器、首页维护、站点预览等组件
├── helper/                 # VitePress 文档站
│   ├── docs/
│   │   ├── guide/          # 文档区（由数据库同步生成，侧边栏来源）
│   │   ├── footer/         # 首屏文档归档区：footer/<分类码>/<slug>.md
│   │   │   └── links.json  # 页脚渲染数据（同步脚本生成）
│   │   ├── assets/         # 文档内图片资源
│   │   └── .vitepress/     # 站点配置与自定义主题
│   └── scripts/
│       └── sync-docs.mjs   # 文档同步脚本（构建/开发前自动执行）
├── helper_change_open.sql  # 初始化 SQL（表结构 + 默认管理员 + 演示数据）
├── Dockerfile / docker-compose.yml
└── .env.example            # 环境变量模板
```

## 首屏文档分类

管理端新增首屏文档时选择分类，文件统一存放于 `helper/docs/footer/<分类码>/<slug>.md`：

| 分类 | 目录码 |
|------|--------|
| 文档 | `docs` |
| 关于 | `about` |
| 资源 | `resources` |
| 相关产品 | `products` |
| 帮助 | `help` |
| 协议 | `legal` |

同步脚本按分类聚合已发布文档生成 `footer/links.json`，站点页脚据此动态渲染分组（同分类文档会替换该组的占位项）。目录码与中文显示名的对照维护在 `helper/scripts/sync-docs.mjs` 的 `CATEGORY_LABELS`。

独立页面不渲染左侧文档目录，仅 `/guide/` 文档区显示侧边栏（见 `helper/docs/.vitepress/config.mjs`）。

## 发布流程

1. 管理后台编辑文档，**存草稿**或**发布**（仅 `PUBLISHED` 会同步到静态站点）
2. 管理端「打包站点」或调用 `GET /api/build/events`（需登录）触发构建，日志实时透传
3. 通过站点预览直接访问构建产物，或 `GET /api/build/download` 下载 ZIP 部署

## 环境变量

复制 `.env.example` 为 `.env`，常用项：

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 数据库连接 | `localhost:3306/helper-change-open` |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | 管理员账号 | `admin` / `admin123` |
| `JWT_SECRET` | 登录令牌签名密钥 | 开发默认值，**生产必改** |
| `HELPER_AI_ENCRYPTION_KEY` | AI 模型 API 密钥的加密键 | 开发默认值，**生产必改** |
| `HELPER_CORS_ORIGINS` | 允许的管理端来源 | `localhost:3000` |
| `HELPER_AI_EXTRA_HOSTS` | 追加 AI 代理白名单主机 | 空 |
| `HELPER_DOCS_PATH` / `HELPER_PROJECT_PATH` | 文档站与工程路径 | `helper/docs/guide` / `helper` |

## 安全说明

- 公开读接口：分类、已发布文档、站点配置、同步接口；写操作与构建需登录
- 登录凭据为服务端签发的 **JWT**，通过 **HttpOnly Cookie** 携带（前端 `credentials: 'include'`）
- 管理员密码以 **BCrypt** 哈希存储，不可逆
- AI 代理 `/api/ai/chat` 需登录，且仅允许白名单内的 HTTPS 主机（见 `helper.ai.allowed-hosts`）
- 生产环境：设置 `SPRING_PROFILES_ACTIVE=prod`、更换全部默认密钥、启用 `COOKIE_SECURE=true`

## 测试

```bash
npm run test:backend   # 需本地 MySQL 中存在 helper-change-open 库及种子数据
```

## License

本项目基于 [Apache-2.0](LICENSE) 协议开源，Copyright (c) 2026 lucidLiu9527。

- 引用或二次分发时，须在显著位置保留 [NOTICE](NOTICE) 中的原作者声明
- 修改后的版本需标注变更内容，并完整保留版权与许可信息
