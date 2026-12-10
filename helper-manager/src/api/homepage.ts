import type { HomepageDocument, HomepageFile, SiteSetting } from '@/types'
import { get, put, del, post, upload } from './request'

export function fetchHomepageFiles() {
  return get<HomepageFile[]>('/homepage/files')
}

export function fetchHomepageFile(id: number) {
  return get<HomepageFile>(`/homepage/files/${id}`)
}

export function createHomepageFile(data: Partial<HomepageFile>) {
  return post<HomepageFile>('/homepage/files', data)
}

export function updateHomepageFile(id: number, data: Partial<HomepageFile>) {
  return put<HomepageFile>(`/homepage/files/${id}`, data)
}

export function deleteHomepageFile(id: number) {
  return del(`/homepage/files/${id}`)
}

export function fetchHomepageDocuments() {
  return get<HomepageDocument[]>('/homepage/documents')
}

export function fetchHomepageDocument(slug: string) {
  return get<HomepageDocument>(`/homepage/documents/${slug}`)
}

export function createHomepageDocument(data: Partial<HomepageDocument>) {
  return post<HomepageDocument>('/homepage/documents', { ...data, status: 'PUBLISHED' })
}

export function updateHomepageDocument(id: number, data: Partial<HomepageDocument>) {
  return put<HomepageDocument>(`/homepage/documents/${id}`, data)
}

export function deleteHomepageDocument(id: number) {
  return del(`/homepage/documents/${id}`)
}

export function fetchSiteSettings() {
  return get<SiteSetting[]>('/settings')
}

export function updateSiteSettings(settings: Record<string, string>) {
  return put<void>('/settings', settings)
}

export function fetchPublicAssets() {
  return get<string[]>('/public-assets')
}

export function uploadPublicAsset(file: File, subDir?: string) {
  const formData = new FormData()
  formData.append('file', file)
  if (subDir) formData.append('subDir', subDir)
  return upload<string>('/public-assets/upload', formData)
}

export function deletePublicAsset(path: string) {
  return del<void>(`/public-assets?path=${encodeURIComponent(path)}`)
}
