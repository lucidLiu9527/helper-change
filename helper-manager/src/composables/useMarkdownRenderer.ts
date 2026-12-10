import MarkdownIt from 'markdown-it'
import type MarkdownItType from 'markdown-it'
import { normalizeMarkdownImageUrl, type MarkdownImageContext } from '@/utils/markdown'

let instance: MarkdownIt | null = null

function applyImageRule(md: MarkdownItType, ctx?: MarkdownImageContext) {
  const defaultRender = md.renderer.rules.image
    ?? ((tokens, idx, options, _env, self) => self.renderToken(tokens, idx, options))

  md.renderer.rules.image = (tokens, idx, options, env, self) => {
    const token = tokens[idx]!
    const src = token.attrGet('src')
    if (src) {
      token.attrSet('src', normalizeMarkdownImageUrl(src, ctx ?? env?.imageContext))
      token.attrSet('loading', 'lazy')
      token.attrSet('decoding', 'async')
    }
    return defaultRender(tokens, idx, options, env, self)
  }
}

export function useMarkdownRenderer(ctx?: MarkdownImageContext) {
  const md = new MarkdownIt({
    html: false,
    linkify: true,
    breaks: true,
  })
  applyImageRule(md, ctx)
  return md
}

export function renderMarkdown(text: string, ctx?: MarkdownImageContext): string {
  if (!text.trim()) return ''
  const md = useMarkdownRenderer(ctx)
  return md.render(text, { imageContext: ctx })
}

// 无上下文单例（非图片敏感场景）
export function renderMarkdownSimple(text: string): string {
  if (!instance) {
    instance = new MarkdownIt({
      html: false,
      linkify: true,
      breaks: true,
    })
  }
  if (!text.trim()) return ''
  return instance.render(text)
}
