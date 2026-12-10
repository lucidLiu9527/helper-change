/**
 * 预览用 Markdown 处理：剥离 YAML frontmatter，避免被误解析为标题/分隔线。
 */
export function stripFrontmatter(markdown: string): string {
  const trimmed = markdown.trimStart()
  if (!trimmed.startsWith('---')) return markdown
  const end = trimmed.indexOf('\n---', 3)
  if (end === -1) return markdown
  const after = trimmed.slice(end + 4).replace(/^\r?\n/, '')
  return after
}

export interface MarkdownImageContext {
  categoryCode?: string
  docId?: number
}

const ABSOLUTE_IMAGE_RE = /https?:\/\/[^)\s"'`]+\/(?:helper\/)?image\/([^)\s"'`]+)/i

/** 将 Markdown 图片地址规范为 /image/...，避免浏览器请求错误静态路径 */
export function normalizeMarkdownImageUrl(src: string, ctx?: MarkdownImageContext): string {
  const raw = src.trim()
  if (!raw) return raw
  if (raw.startsWith('data:')) return raw

  const absolute = raw.match(ABSOLUTE_IMAGE_RE)
  if (absolute?.[1]) {
    return `/image/${absolute[1]}`
  }

  if (/^https?:\/\//i.test(raw)) {
    return raw
  }

  if (raw.startsWith('/image/') || raw.startsWith('/public-files/')) {
    return raw
  }

  let path = raw.replace(/^\/+/, '')
  if (ctx?.categoryCode && !path.includes('/') && ctx.docId) {
    path = `${ctx.categoryCode}/${ctx.docId}/${path}`
  } else if (ctx?.categoryCode && !path.startsWith(`${ctx.categoryCode}/`)) {
    path = `${ctx.categoryCode}/${path}`
  }

  return `/image/${path}`
}

/** 批量修正正文中的图片 Markdown 链接 */
export function normalizeMarkdownImageRefs(markdown: string, ctx?: MarkdownImageContext): string {
  return markdown.replace(/!\[([^\]]*)\]\(([^)]+)\)/g, (full, alt, src) => {
    const normalized = normalizeMarkdownImageUrl(src, ctx)
    return normalized === src ? full : `![${alt}](${normalized})`
  })
}
