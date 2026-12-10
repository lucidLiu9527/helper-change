# 项目上下文 · 帮助文档中心

## 仓库结构

```
helper-change/
├── helper/              # VitePress 文档站（对外发布）
│   └── docs/
│       ├── .vitepress/  # 主题、配置、自定义组件
│       └── **/*.md      # 文档正文
├── helper-manager/      # Vue 3 管理后台（本工具）
│   └── src/
├── src/main/java/       # Spring Boot 后端 API
└── supabase/            # 设计参考（preview-dark.html）
```

## 技术栈

| 层级 | 技术 |
|------|------|
| 文档站 | VitePress、Vue 3、自定义 HomeHero 等组件 |
| 管理端 | Vue 3 + Pinia + Milkdown（GFM + 数学公式） |
| 后端 | Spring Boot、Bearer Token 鉴权 |
| 构建 | `pnpm` workspace，`/api/build` 触发 VitePress 构建 |

## 文档数据模型

- **分类 (Category)**：`code`（URL 路径段）、`name`、`sortOrder`
- **文档 (Document)**：`title`、`slug`、`content`（Markdown）、`status`（DRAFT / PUBLISHED）、`frontmatter`（JSON）、`sortOrder`
- 图片资源：`/image/{category}/{docId}/{filename}`

## 设计规范

- 主色 `#3ecf8e`，深色背景 `#0f0f0f` / `#171717`
- 克制双色，参照 Supabase dark 风格
- 文档站支持日/夜主题切换（`appearance: true`）

## 回答约束

- 修改建议应可直接粘贴进 Markdown 编辑器
- 涉及路径时使用仓库内真实路径
- 不要编造不存在的 API 或配置项
