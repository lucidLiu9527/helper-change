export type ApplyMode = 'replace' | 'append' | 'partial'

export interface ParsedDocument {
  mode: ApplyMode
  heading?: string
  file?: string
  content: string
}

export interface ParsedAiReply {
  explanation: string
  document?: ParsedDocument
  documents?: ParsedDocument[]
  /** 无结构化标签时的兜底 Markdown */
  legacyMarkdown?: string
}

const REPLY_BLOCK = /<helper-reply>([\s\S]*?)<\/helper-reply>/i
const EXPLANATION = /<explanation>([\s\S]*?)<\/explanation>/i
const DOCUMENT_START = /<document([^>]*)>/gi

function parseDocumentAttrs(attrStr: string): Pick<ParsedDocument, 'mode' | 'heading' | 'file'> {
  const modeRaw = attrStr.match(/mode=["']([^"']+)["']/i)?.[1]?.toLowerCase()
  const mode: ApplyMode =
    modeRaw === 'append' ? 'append' : modeRaw === 'partial' ? 'partial' : 'replace'
  const heading = attrStr.match(/heading=["']([^"']+)["']/i)?.[1]?.trim()
  const file = attrStr.match(/(?:file|path|target)=["']([^"']+)["']/i)?.[1]?.trim()
  return { mode, heading, file }
}

function extractLegacyMarkdown(text: string): string | null {
  const blocks: string[] = []
  const re = /```(?:markdown|md)?\s*\n([\s\S]*?)```/gi
  let m: RegExpExecArray | null
  while ((m = re.exec(text)) !== null) {
    if (m[1]?.trim()) blocks.push(m[1].trim())
  }
  if (!blocks.length) return null
  if (blocks.length === 1) return blocks[0]!
  return blocks.join('\n\n')
}

function extractFencedDocuments(text: string): ParsedDocument[] {
  const docs: ParsedDocument[] = []
  const re = /```([a-zA-Z0-9_-]+)?([^\n`]*)\n([\s\S]*?)```/g
  let match: RegExpExecArray | null
  while ((match = re.exec(text)) !== null) {
    const lang = match[1]?.trim().toLowerCase() ?? ''
    const meta = match[2]?.trim() ?? ''
    const content = match[3]?.trim() ?? ''
    if (!content) continue

    const before = text.slice(Math.max(0, (match.index ?? 0) - 240), match.index)
    const file =
      meta.match(/(?:file|path|target)=?["']?([^\s"'`]+\.(?:vue|css|md|ts|js|json))["']?/i)?.[1]
      ?? meta.match(/([^\s"'`]+\.(?:vue|css|md|ts|js|json))/i)?.[1]
      ?? before.match(/([.\w/-]+\.(?:vue|css|md|ts|js|json))\s*[:：]?\s*$/i)?.[1]
      ?? before.match(/[`"'（(]?([.\w/-]+\.(?:vue|css|md|ts|js|json))[`"')）]?\s*$/i)?.[1]

    const supportedLang = ['vue', 'css', 'markdown', 'md', 'ts', 'js', 'json'].includes(lang)
    if (file || supportedLang) {
      docs.push({ mode: 'replace', file, content })
    }
  }
  return docs.filter(doc => doc.file || docs.length === 1)
}

function extractExplanation(text: string, fallbackInner: string): string {
  const closed = text.match(EXPLANATION)?.[1]?.trim()
  if (closed) return closed

  const open = text.match(/<explanation>([\s\S]*?)(?=<document\b|<\/helper-reply>|$)/i)?.[1]?.trim()
  if (open) return open

  const firstDoc = fallbackInner.search(/<document\b/i)
  if (firstDoc > 0) {
    return fallbackInner
      .slice(0, firstDoc)
      .replace(/<\/?helper-reply>/gi, '')
      .replace(/<\/?explanation>/gi, '')
      .trim()
  }
  return ''
}

function extractDocuments(inner: string, includeOpen = false): ParsedDocument[] {
  const documents: ParsedDocument[] = []
  const starts = [...inner.matchAll(DOCUMENT_START)]
  for (const [index, start] of starts.entries()) {
    const startIndex = start.index ?? 0
    const contentStart = startIndex + start[0].length
    const closeRe = /<\/document>/gi
    closeRe.lastIndex = contentStart
    const close = closeRe.exec(inner)
    const nextStart = starts[index + 1]?.index ?? inner.length
    const isClosed = Boolean(close && close.index < nextStart)
    if (!isClosed && !includeOpen) continue

    const contentEnd = isClosed ? close!.index : nextStart
    const content = inner
      .slice(contentStart, contentEnd)
      .replace(/<\/helper-reply>[\s\S]*$/i, '')
      .trim()
    if (!content) continue
    documents.push({ ...parseDocumentAttrs(start[1] ?? ''), content })
  }
  return documents
}

/** 解析助手回复中的结构化文档块 */
export function parseAiReply(text: string, options: { partial?: boolean } = {}): ParsedAiReply | null {
  if (!text?.trim()) return null

  const block = text.match(REPLY_BLOCK)
  const openBlock = text.match(/<helper-reply>([\s\S]*)/i)
  const inner = block?.[1] ?? (options.partial ? openBlock?.[1] : undefined)
  if (inner !== undefined) {
    const explanation = extractExplanation(text, inner)
    const documents = extractDocuments(inner, Boolean(options.partial))
    if (documents.length || explanation) {
      return { explanation, document: documents[0], documents }
    }
  }

  const documents = extractDocuments(text, Boolean(options.partial))
  if (documents.length) {
    return { explanation: extractExplanation(text, text), document: documents[0], documents }
  }

  if (!options.partial) {
    const fencedDocuments = extractFencedDocuments(text)
    if (fencedDocuments.length) {
      const explanation = text.replace(/```[\s\S]*?```/g, '').trim()
      return {
        explanation,
        document: fencedDocuments[0],
        documents: fencedDocuments,
        legacyMarkdown: fencedDocuments.length === 1 ? fencedDocuments[0]?.content : undefined,
      }
    }
  }

  const legacy = !options.partial ? extractLegacyMarkdown(text) : null
  if (legacy) {
    return {
      explanation: text.replace(/```[\s\S]*?```/g, '').trim(),
      legacyMarkdown: legacy,
      document: { mode: 'replace', content: legacy },
      documents: [{ mode: 'replace', content: legacy }],
    }
  }

  return null
}

export interface ReplyViewSection {
  type: 'explanation' | 'document' | 'markdown'
  markdown: string
  label?: string
  mode?: ApplyMode
  file?: string
  index?: number
}

/** 聊天区展示：拆成说明 + 文档预览等区块 */
export function buildReplyViewSections(text: string): ReplyViewSection[] {
  const parsed = parseAiReply(text, { partial: true })
  if (parsed) {
    const sections: ReplyViewSection[] = []
    if (parsed.explanation) {
      sections.push({ type: 'explanation', markdown: parsed.explanation, label: '说明' })
    }
    if (parsed.documents?.length) {
      for (const [index, doc] of parsed.documents.entries()) {
      const modeLabel =
        doc.mode === 'append' ? '追加内容'
          : doc.mode === 'partial' ? '章节更新'
            : '文档预览'
      sections.push({
        type: 'document',
        markdown: doc.content,
        label: doc.file ? `${modeLabel} · ${doc.file}` : modeLabel,
        mode: doc.mode,
        file: doc.file,
        index,
      })
      }
    }
    if (sections.length) return sections
  }

  const stripped = text
    .replace(/<\/?helper-reply>/gi, '')
    .replace(/<\/?explanation>/gi, '')
    .replace(/<document[^>]*>/gi, '')
    .replace(/<\/document>/gi, '')
    .trim()

  return [{ type: 'markdown', markdown: stripped || text }]
}

/** @deprecated 使用 buildReplyViewSections + Markdown 渲染 */
export function formatReplyForDisplay(text: string): string {
  const sections = buildReplyViewSections(text)
  return sections.map(s => s.markdown).join('\n\n')
}

function escapeRegExp(s: string) {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

/** 将 AI 文档块合并进当前 Markdown */
export function mergeDocumentIntoEditor(
  current: string,
  doc: ParsedDocument,
): string {
  const content = doc.content.trim()
  if (!content) return current

  switch (doc.mode) {
    case 'append':
      return current.trimEnd() ? `${current.trimEnd()}\n\n${content}` : content
    case 'partial': {
      if (!doc.heading) return content
      return replaceSectionByHeading(current, doc.heading, content)
    }
    case 'replace':
    default:
      return content
  }
}

function replaceSectionByHeading(body: string, heading: string, newSection: string): string {
  const levelMatch = heading.match(/^(#+)\s+/)
  const level = levelMatch?.[1]?.length ?? 2
  const title = heading.replace(/^#+\s+/, '').trim()
  const headingRe = new RegExp(`^#{${level}}\\s+${escapeRegExp(title)}\\s*$`, 'm')
  const match = headingRe.exec(body)
  if (!match || match.index === undefined) {
    return body.trimEnd() ? `${body.trimEnd()}\n\n${newSection.trim()}` : newSection.trim()
  }

  const start = match.index
  let contentStart = match.index + match[0].length
  if (body[contentStart] === '\r') contentStart++
  if (body[contentStart] === '\n') contentStart++

  const rest = body.slice(contentStart)
  const nextRe = new RegExp(`^#{1,${level}}\\s+`, 'm')
  const nextMatch = nextRe.exec(rest)
  const end = nextMatch ? contentStart + nextMatch.index : body.length

  const before = body.slice(0, start)
  const after = body.slice(end)
  const section = newSection.trimEnd()
  if (!after) return before + section
  return before + section + (after.startsWith('\n') ? after : `\n${after}`)
}

export function getApplicableDocument(text: string): ParsedDocument | null {
  const parsed = parseAiReply(text)
  if (!parsed) return null
  if (parsed.document?.content) return parsed.document
  if (parsed.legacyMarkdown) {
    return { mode: 'replace', content: parsed.legacyMarkdown }
  }
  return null
}

export function getApplicableDocuments(text: string): ParsedDocument[] {
  const parsed = parseAiReply(text)
  if (!parsed) return []
  if (parsed.documents?.length) return parsed.documents
  if (parsed.document?.content) return [parsed.document]
  return []
}
