import type { DocContext } from '@/ai/systemPrompt'
import { buildHomepageChatContext } from '@/ai/homepagePrompt'
import type { AiChatContextPayload, AiEditorContext, AiFileTarget } from '@/types/aiEditor'

export function buildChatContextPayload(
  ctx: AiEditorContext,
  content: string,
  target?: AiFileTarget | null,
  relatedFiles: AiFileTarget[] = [],
): AiChatContextPayload {
  const targetContent = target?.content ?? content
  if (ctx.kind === 'document') {
    return {
      kind: 'document',
      target: target ? { id: target.id, label: target.label } : undefined,
      document: {
        title: target?.title ?? ctx.title,
        slug: ctx.slug,
        categoryName: ctx.categoryName,
        categoryCode: ctx.categoryCode,
        status: ctx.status,
        content: targetContent,
        frontmatter: ctx.frontmatter,
      },
    }
  }
  return {
    kind: ctx.kind,
    target: target ? { id: target.id, label: target.label } : undefined,
    homepage: {
      ...buildHomepageChatContext(ctx, targetContent),
      title: target?.title ?? ctx.title,
      fileName: target?.fileName ?? ctx.fileName,
      filePath: target?.filePath ?? ctx.filePath,
      fileType: target?.fileType ?? ctx.fileType,
      targetLabel: target?.label,
      relatedFiles: relatedFiles.map(file => ({
        id: file.id,
        label: file.label,
        title: file.title,
        fileName: file.fileName,
        filePath: file.filePath,
        fileType: file.fileType,
        content: file.current ? content : file.content,
        current: file.current,
      })),
    },
  }
}

/** @deprecated 使用 buildChatContextPayload */
export function toDocContext(ctx: AiEditorContext, content: string): DocContext | null {
  if (ctx.kind !== 'document') return null
  return {
    title: ctx.title,
    slug: ctx.slug,
    categoryName: ctx.categoryName,
    categoryCode: ctx.categoryCode,
    status: ctx.status,
    content,
    frontmatter: ctx.frontmatter,
  }
}
