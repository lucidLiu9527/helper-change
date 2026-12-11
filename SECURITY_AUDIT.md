# 安全审计报告

## 1. 审计概况

| 项 | 内容 |
|---|---|
| 审计日期 | 2026-12-11 |
| 审计分支 / Commit | `main` @ `323701d`（修复前基线） |
| 检查范围 | 后端源码全部 Controller/Service/Config、Spring Security 配置、前端渲染与构建、Docker/Compose、SQL 初始化、依赖与 lock 文件、Git 历史、CI |
| 扫描工具 | 人工代码审计 + `grep` 全量检索 + GitHub Advisory 数据库（GHSA/CVE 查询）+ `mvn test` |
| 动态测试 | 使用 MockMvc 集成测试执行（46 项，全部通过） |
| 完整构建 | `mvn -DskipTests package` ✓、`pnpm --dir helper-manager build` ✓、`pnpm --dir helper docs:build` ✓ |

审计原则：区分本地开发与生产部署；不为消除告警而破坏本地体验；生产环境关键配置 Fail Fast。

## 2. 问题清单

| ID | 等级 | 文件位置 | 问题描述 | 影响范围 | 利用条件 | 修复方案 | 状态 | 测试结果 |
|---|---|---|---|---|---|---|---|---|
| SEC-01 | P0 | `helper-manager/pnpm-lock.yaml`（vite 8.0.11）、`helper/pnpm-lock.yaml`（vite 7.3.3） | Vite 开发服务器 RCE（GHSA-p4f5-76q4-ffq7 / CVSS 9.1），受影响 8.0.0–8.1.6、7.0.0–7.3.7 | 本地开发 | 开发服务器暴露网络且收到特制请求 | 升级 vite 至 8.4.2（manager）/ 7.3.8（helper），lock 文件同步更新 | 已修复 | 两项目构建通过 |
| SEC-02 | P0 | `helper-manager/vite.config.ts:21` | 开发服务器 `host: '0.0.0.0'` 暴露局域网，放大 SEC-01 影响并暴露本地文件 | 本地开发 | 同网段访问 3000 端口 | 默认改为 `127.0.0.1`，需要时用 `VITE_DEV_HOST=0.0.0.0` 显式开启 | 已修复 | 构建通过 |
| SEC-03 | P1 | `HomepageController.java`、`HomepageDocumentService.java` | 公开接口 `/api/homepage/documents` 与 `/{slug}` 直接调用 `list()`/`getBySlug()`，无发布状态过滤，草稿内容可被未登录用户读取 | 生产 + 本地 | 未登录请求公开接口 | 公开访问仅返回 `PUBLISHED`（`listPublished()` / `getPublishedBySlug()`），已登录返回全部 | 已修复 | `draftHiddenFromPublicList`、`draftDetailHiddenFromPublic` 通过 |
| SEC-04 | P1 | `HomepageDocumentService.java` | `writeToDisk`/`deleteFromDisk` 直接 `resolve(filePath)`，`filePath` 可由 API 传入，存在路径穿越读写 | 生产 + 本地 | 登录后提交含 `../` 的 filePath | 统一使用 `PathSafety.safeResolve` 强制边界校验 | 已修复 | `homepageDocPathTraversalRejected` 通过 |
| SEC-05 | P1 | `HomepageFileService.java` | `resolveFilePath` 无根目录边界检查，模板文件路径可越界 | 生产 + 本地 | 登录后提交越界 filePath | 同上，`PathSafety.safeResolve` | 已修复 | 编译与集成测试通过 |
| SEC-06 | P1 | `SiteSettingService.java`、`HomepageController.java` | 公开 `/api/settings` 返回全部配置记录，未来新增敏感配置会被自动暴露 | 生产 + 本地 | 未登录请求 | 新增 `listPublic()` 白名单（仅 7 个站点展示字段），公开接口只返回白名单 | 已修复 | `nonWhitelistedSettingHidden` 通过 |
| SEC-07 | P1 | `SecurityConfig.java`（CSRF 全局关闭 + Cookie 认证） | 写操作缺少来源校验，Cookie 认证下存在 CSRF 面（SameSite=Lax 已提供部分缓解） | 生产 | 诱导已登录管理员发起跨站写请求 | 新增 `OriginValidationFilter`：POST/PUT/DELETE/PATCH 携带 Origin/Referer 时必须命中白名单；无来源（curl/测试）放行 | 已修复 | `crossSiteWriteRejected`、`trustedOriginWriteAllowed` 通过 |
| SEC-08 | P1 | `application-prod.yaml` | 生产 profile 未配置 `helper.ai.encryption-key`，会回退到 `application.yaml` 的开发默认值 | 生产 | 生产部署未注入 `HELPER_AI_ENCRYPTION_KEY` | prod 配置 `encryption-key: ${HELPER_AI_ENCRYPTION_KEY}`（无默认值，缺失即启动失败） | 已修复 | 编译通过 |
| SEC-09 | P1 | `application-prod.yaml` | 生产 profile 未覆盖数据源密码，会回退默认 `123456` | 生产 | 生产未注入 `DB_PASSWORD` | prod 配置 `spring.datasource.password: ${DB_PASSWORD}`（必填） | 已修复 | 编译通过 |
| SEC-10 | P1 | `AiProxyController.java` | AI 端点仅校验 host 白名单与 HTTPS，未检查 DNS 解析结果，自定义域名可指向内网（SSRF） | 生产 + 本地 | 管理员配置的 baseUrl 域名解析到内网 | 解析后拒绝环回/链路本地/站点本地/组播/任意地址 | 已修复 | 代码审查（需真实 DNS 才能触发） |
| SEC-11 | P2 | `BuildService.runCommand` | 先 `readLine()` 读完输出再 `waitFor(timeout)`，进程无输出挂起时超时永不生效 | 生产 | 构建子进程挂起 | 输出读取移至独立线程，主线程 `waitFor` 超时后杀子进程树；日志限制 5000 行 | 已修复 | `BuildServiceTest` 通过 |
| SEC-12 | P2 | `AiProxyController.java:80` | 上游错误响应 `readAllBytes()` 无大小限制，可被超大响应占满内存 | 生产 | 上游返回超大错误体 | 限制读取 64KB | 已修复 | 编译通过 |
| SEC-13 | P2 | `docker-compose.yml` | 后端 `DB_PASSWORD` 存在兜底 `:-123456`，与 MySQL 的必填规则不一致 | 部署 | 未设置变量时静默使用弱密码 | 统一改为 `${DB_PASSWORD:?}` 必填 | 已修复 | 配置审查 |
| SEC-14 | P2 | 仓库根目录 | 缺少自动化安全检查（依赖扫描、Secret 扫描、测试、构建） | 维护 | — | 新增 `.github/workflows/ci.yml`：MySQL 服务 + `mvn test`、前端 type-check/契约测试/构建、gitleaks、内部关键词阻断 | 已修复 | CI 配置在 GitHub 端生效后验证 |

### 审计确认无问题（已存在正确实现）

| 项 | 结论 |
|---|---|
| 上传路径穿越 | 已由 `PathSafety.safeResolve` 覆盖（DocumentAssetService、PublicAssetController） |
| 上传内容校验 | `FileSignatureValidator` 按 magic bytes 校验，svg 已移出白名单 |
| 生产弱口令 | `AdminUserInitializer` 在 prod 下拒绝 `admin123` 等弱口令启动 |
| 构建触发 CSRF | `BuildTriggerGuard` 校验 Sec-Fetch-Site + Origin 白名单 |
| AI API Key 存储/返回 | AES-GCM 加密存储；VO 仅返回掩码 `apiKeyMask` 与 `hasApiKey`，不解密返回 |
| AI Key 日志 | 全代码检索无 key 日志输出 |
| JWT/Cookie | 校验签名与过期；HttpOnly；prod `Secure=true`；SameSite=Lax |
| 密码哈希 | BCrypt |
| 登录限流 | 5 次 / 15 分钟（username\|IP），key 上限 10000 |
| 安全响应头 | nosniff / frame deny / Referrer-Policy same-origin |
| 前端 XSS | Markdown 渲染 `html: false`；构建未开启 sourcemap |
| 依赖版本 | Vite 已升级；Spring Security / Jackson 跟随 Spring Boot 3.3.7 管理版本 |
| Docker 变量 | MySQL 与后端密码变量统一为必填 `DB_PASSWORD`（修复后） |

## 3. 配置说明

### 3.1 生产环境必须配置的环境变量

| 变量 | 作用 | 本地默认 | 生产校验 |
|---|---|---|---|
| `DB_URL` | 数据库连接 | `localhost:3306/helper-change-open` | 建议显式指定 |
| `DB_USERNAME` | 数据库用户 | `root` | 建议显式指定 |
| `DB_PASSWORD` | 数据库密码 | `123456`（仅 dev） | **必填**，缺失启动失败 |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | 初始管理员 | `admin` / `admin123`（仅 dev） | **必填**，弱口令拒绝启动 |
| `JWT_SECRET` | 登录令牌签名 | 开发默认串 | **必填**，缺失启动失败 |
| `HELPER_AI_ENCRYPTION_KEY` | AI Key 加密 | 开发默认串 | **必填**，缺失启动失败 |
| `HELPER_CORS_ORIGINS` | 允许来源白名单（同时用于写操作 Origin 校验） | `localhost:3000` | **必填** |
| `COOKIE_SECURE` | Cookie 仅 HTTPS | `false` | 建议 `true`（配合 HTTPS 反代） |
| `HELPER_AI_EXTRA_HOSTS` | 追加 AI 代理白名单域名 | 空 | 按需 |

### 3.2 生成安全密钥

```bash
# JWT 与加密密钥（≥ 32 字节随机串）
openssl rand -base64 48
```

### 3.3 Docker 部署示例

```bash
cp .env.example .env
# 编辑 .env：设置 DB_PASSWORD、ADMIN_PASSWORD、JWT_SECRET、HELPER_AI_ENCRYPTION_KEY
mvn -DskipTests package
docker compose up -d --build
```

`docker compose config` 在缺少必填变量时会直接报错退出。

## 4. 未解决问题与剩余风险

| 项 | 风险 | 原因 | 建议 |
|---|---|---|---|
| Spring Boot 3.3.7 | 低 | 3.3 线已停止常规更新；升级至 3.4/3.5 需验证 MyBatis-Flex 兼容性，本次未执行以避免破坏现有功能 | 后续单独安排升级分支并完整回归 |
| DNS rebinding 完整防护 | 低 | 当前在解析层拒绝内网 IP，连接时未二次校验 | 高安全要求部署可在网关层限制出网 |
| Git 历史旧对象 | 无实际风险 | 历史 SQL 中管理员哈希为 BCrypt 不可逆；内部品牌名已在 2026-12-11 force push 清理，GitHub 侧约 90 天 GC | 无需操作 |
| XSS 额外防线 | 低 | Markdown 已禁用原始 HTML，未引入 DOMPurify | 若未来开放 HTML 渲染，应引入净化库 |
| VitePress alpha 版本 | 低 | 使用 `2.0.0-alpha.15` 以获取所需特性，内置依赖 vite 已通过直接依赖固定在 7.3.8 | 跟踪上游稳定版，适时升级 |

## 5. 自动化测试覆盖

新增 `SecurityHardeningTest`（7 项）：草稿列表/详情隔离、配置白名单、路径穿越拒绝、跨站写拒绝、白名单来源放行、未登录写拒绝。连同既有测试共 **46 项全部通过**。

## 6. 最终安全评分

| 维度 | 权重 | 得分 | 依据 |
|---|---:|---:|---|
| 敏感信息与配置管理 | 15% | 14 | prod 关键密钥 Fail Fast；示例配置仅占位符；历史品牌名已清理 |
| 身份认证与权限控制 | 20% | 18 | JWT + HttpOnly Cookie + BCrypt + 登录限流；草稿与公开内容隔离 |
| API 与数据访问安全 | 15% | 14 | 公开接口发布过滤；配置白名单；写操作来源校验 |
| 文件与输入安全 | 15% | 14 | 统一 PathSafety；签名校验；上传大小限制 |
| AI 服务与第三方集成安全 | 10% | 9 | Key 加密存储/掩码返回；host 白名单 + 内网地址拒绝；响应大小限制 |
| 依赖与供应链安全 | 10% | 9 | Vite 高危漏洞已修复；Spring Boot 待升级 |
| 日志、部署与运行安全 | 10% | 9 | 构建超时修复；日志行数限制；Docker 变量一致；安全响应头 |
| 自动化测试与安全维护 | 5% | 4.5 | CI（测试/构建/Secret 扫描/关键词阻断） |
| **合计** | 100% | **91.5** | **A-** |
