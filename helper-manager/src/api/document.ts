import type { Category, Document } from '@/types'
import { get, post, put, del } from './request'

export function fetchCategories() {
  return get<Category[]>('/categories')
}

export function fetchDocuments(code: string) {
  return get<Document[]>(`/categories/${code}/documents`)
}

export function fetchDocument(code: string, slug: string) {
  return get<Document>(`/categories/${code}/documents/${slug}`)
}

export function saveDocument(id: number, data: Partial<Document>) {
  return put<Document>(`/documents/${id}`, data)
}

export function createDocument(data: { categoryId: number; title: string; slug: string; content: string; status?: string }) {
  return post<Document>('/documents', { ...data, status: data.status ?? 'DRAFT' })
}

export function publishDocument(id: number, data: Partial<Document>) {
  return put<Document>(`/documents/${id}`, { ...data, status: 'PUBLISHED' })
}

export function deleteDocument(id: number) {
  return del(`/documents/${id}`)
}

export function createCategory(data: { name: string; code: string; sortOrder: number }) {
  return post<Category>('/categories', data)
}

export function updateCategory(id: number, data: Partial<Category>) {
  return put<Category>(`/categories/${id}`, data)
}

export function deleteCategory(id: number) {
  return del(`/categories/${id}`)
}
