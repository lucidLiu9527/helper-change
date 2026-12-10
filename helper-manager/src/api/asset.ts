import { post, upload, get } from './request'
import { getApiBase } from './request'

export function uploadAsset(docId: number, formData: FormData) {
  return upload<{ url: string }>(`/documents/${docId}/assets/upload`, formData)
}

export function cleanupAssets(docId: number, usedUrls: string[]) {
  return post(`/documents/${docId}/assets/cleanup`, usedUrls)
}

export function fetchCategoryImages(code: string) {
  return get<string[]>(`/categories/${code}/images`)
}

export function getBuildUrl(): string {
  return `${getApiBase()}/build`
}
