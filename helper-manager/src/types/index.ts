export interface Category {
  id: number
  name: string
  code: string
  parentId: number | null
  sortOrder: number
  description: string | null
  createdAt: string
  updatedAt: string
  children?: Category[]
}

export interface Document {
  id: number
  categoryId: number
  title: string
  slug: string
  content: string
  frontmatter: string | null
  status: string
  sortOrder: number
  createdAt: string
  updatedAt: string
}

export interface HomepageFile {
  id: number
  fileName: string
  filePath: string
  content: string
  fileType: string
  description: string | null
  sortOrder: number
  createdAt: string
  updatedAt: string
}

export interface HomepageDocument {
  id: number
  title: string
  slug: string
  filePath: string
  content: string
  status: string
  sortOrder: number
  createdAt: string
  updatedAt: string
}

export interface SiteSetting {
  id: number
  settingKey: string
  settingValue: string
  description: string | null
  updatedAt: string
}

export interface Result<T> {
  code: number
  message: string
  data: T
}

export type ActivityType = 'edit' | 'save' | 'publish' | 'ai' | 'snapshot' | 'comment' | 'apply'

export interface ActivityItem {
  id: number
  type: ActivityType
  docId?: number
  docTitle?: string
  summary: string
  user: string
  at: number
}
