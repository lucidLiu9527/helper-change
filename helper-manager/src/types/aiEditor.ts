export type AiEditorKind = 'document' | 'homepage-file' | 'homepage-doc'

export interface AiEditorContext {
  kind: AiEditorKind
  title?: string
  slug?: string
  fileName?: string
  filePath?: string
  fileType?: string
  categoryName?: string
  categoryCode?: string
  status?: string
  frontmatter?: string
  entityId?: number
}

export interface AiFileTarget {
  id: string
  label: string
  fileName?: string
  filePath?: string
  fileType?: string
  title?: string
  content?: string
  current?: boolean
}

export interface AiChatContextPayload {
  kind: AiEditorKind
  target?: {
    id: string
    label: string
  }
  document?: {
    title?: string
    slug?: string
    categoryName?: string
    categoryCode?: string
    status?: string
    content?: string
    frontmatter?: string
  }
  homepage?: {
    title?: string
    fileName?: string
    filePath?: string
    fileType?: string
    content?: string
    frontmatter?: string
    targetLabel?: string
    relatedFiles?: AiFileTarget[]
  }
}
