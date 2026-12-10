# VitePress 文档规范

## 配置文件

主配置：`helper/docs/.vitepress/config.mjs`

- `appearance: true` — 内置日/夜切换
- `themeConfig.nav` / `sidebar` — 导航与侧栏（部分可由构建同步）
- `head` — favicon、meta 等

## Frontmatter

文档顶部 YAML 块示例：

```yaml
---
title: 页面标题
description: SEO 描述
---
```

管理端 `Document.frontmatter` 字段与此对应，保存时写入文件头。

## 自定义主题

- `helper/docs/.vitepress/theme/custom.css` — 全局样式 token
- `helper/docs/.vitepress/theme/components/` — 首页 HomeHero、HomeFeatures 等 Vue 组件
- 组件在 markdown 中通过 `<HomeHero />` 等形式引用

## 链接与资源

- 站内链接：相对路径 `/guide/xxx` 或 `./sibling`
- 图片：优先使用管理端上传后的 `/image/...` 路径
- 外链：完整 `https://` URL

## 构建与发布

1. 管理端编辑 → 存草稿 / 发布
2. 发布触发 sync，将 Markdown 写入 `helper/docs/`
3. `POST /api/build` 或侧栏「构建站点」触发 VitePress build
4. 产物部署到静态托管

## 常见任务

| 任务 | 注意点 |
|------|--------|
| 新增导航项 | config.mjs `nav` 或 sync 逻辑 |
| 首页改版 | `index.md` + theme 组件 |
| 代码高亮 | 使用 GFM 围栏代码块并标注语言 |
| 数学公式 | `$$` 块级、`$` 行内（需 KaTeX） |
