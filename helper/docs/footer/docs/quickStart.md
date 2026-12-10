---
title: 快速上手
description: 帮助文档中心快速上手：创建分类、编写 Markdown、上传图片、发布并构建站点
---

# 快速上手

帮助文档中心（下称「文档中心」）用同一份 Markdown 源文件同时驱动管理端编辑与 VitePress 站点发布。本页用五分钟走完「建分类 → 写文档 → 传图 → 发布 → 构建」的完整链路。

## 准备工作

- 管理端访问地址与 Bearer Token 登录凭证，由管理员分配
- 现代浏览器（Chrome / Edge 最新版）
- 仓库中已存在站点目录 `helper/docs/` 与站点配置 `helper/docs/.vitepress/config.mjs`

## 界面概览

管理端分为三个工作区：

| 工作区 | 作用 | 影响的文件 |
|--------|------|------------|
| 文档 | 左侧分类树 + 文档双栏编辑（源码 / Milkdown 预览） | `helper/docs/**/*.md` |
| 首屏管理 | 首页模板 Vue 组件、首屏 Markdown、站点设置 | `.vitepress/theme/`、`index.md`、`config.mjs` |
| 协作 | 快照与批注，用于多人维护时留痕 | 不直接改动站点文件 |

## 1. 创建分类

分类决定文档的访问路径前缀，三个字段如下：

| 字段 | 说明 | 示例 |
|------|------|------|
| `code` | URL 路径段，文档路径的前缀 | `guide` |
| `name` | 导航与侧栏中展示的名称 | 使用指南 |
| `sortOrder` | 同级排序，数字越小越靠前 | `10` |

::: warning 注意
`code` 会体现在文档 URL（`/guide/xxx`）与图片路径中。发布后修改会导致旧链接和已引用图片失效，请创建时一次定好。
:::

## 2. 新建文档

在目标分类下新建文档，填写以下字段：

| 字段 | 说明 |
|------|------|
| `title` | 页面标题，同时写入 frontmatter 的 `title` |
| `slug` | 文件名与访问路径，建议小写英文加短横线，如 `getting-started` |
| `content` | Markdown 正文 |
| `frontmatter` | JSON 结构，保存时序列化写入文件头 |
| `sortOrder` | 在侧栏同级的排序位置 |

## 3. 编写内容

编辑器左栏是 Markdown 源码，右栏是 Milkdown 实时预览。写作约定：

- 每页仅一个一级标题，且与 `title` 保持一致
- 层级递进，不跳级：`##` → `###`
- 围栏代码块必须标注语言
- 操作步骤用短列表，长段描述改写成要点

````markdown
## 安装

安装依赖后启动开发服务：

```bash
pnpm install
```

::: tip 提示
命令前的 `$` 仅为提示符，复制时去掉。
:::
````

## 4. 插入图片

1. 将截图直接粘贴进编辑器
2. 为图片命名并上传
3. 上传成功后的路径规则为 `/image/{category}/{docId}/{filename}`

正文中引用：

```markdown
![分类树的展开与文档列表](/image/guide/1024/category-tree.png)
```

- `alt` 必填且要有意义，不要写「截图」这类占位文字
- 编辑器中的待上传图片计数在发布前应清零，否则线上会缺图

## 5. 存草稿与发布

| 操作 | 文档状态 | 可见范围 |
|------|----------|----------|
| 存草稿 | `DRAFT` | 仅管理端可见 |
| 发布 | `PUBLISHED` | 同步写入 `helper/docs/`，可被构建发布 |

::: tip 提示
切换文档前若有未保存修改，管理端会提示确认，避免误丢内容。
:::

## 6. 构建站点

「发布」只负责把 Markdown 写入站点目录，线上产物需要重新构建：

1. 在侧栏点击「构建站点」，触发 `POST /api/build`
2. 后端执行 VitePress 构建，读取 `helper/docs/`
3. 构建产物部署到静态托管，页面正式生效

构建接口需要 Bearer Token 鉴权，命令行触发示例：

```bash
curl -X POST "$DOCS_HOST/api/build" \
  -H "Authorization: Bearer $TOKEN"
```

## 完整示例

一个可直接保存的文档，包含 frontmatter、正文与代码块：

````markdown
---
title: 构建接口
description: 通过 HTTP 触发站点构建
---

# 构建接口

发布文档后调用构建接口即可上线。

## 请求

```bash
curl -X POST "$DOCS_HOST/api/build" \
  -H "Authorization: Bearer $TOKEN"
```
````

## 常见问题

| 现象 | 排查方向 |
|------|----------|
| 切换文档时弹出确认框 | 当前文档有未保存修改，先「存草稿」再切换 |
| 图片在线上 404 | 确认路径为 `/image/{category}/{docId}/{filename}` 且已上传成功 |
| 发布后文档站未更新 | 发布只写文件，需要再触发一次构建 |
| 导航或侧栏没有新页面 | 导航与侧栏部分由构建同步，重新构建站点即可 |

## 下一步

- 首页改版：在「首屏管理」中调整首页模板组件与首屏 Markdown
- 批量维护：结构性调整前先在「协作」中创建快照
- 发布前对照检查清单：标题层级、代码块语言标注、图片 `alt`、站内链接与 slug 一致、frontmatter 的 `title` 与 `description` 已更新