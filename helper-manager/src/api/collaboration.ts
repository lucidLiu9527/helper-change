import { del, get, post, put } from './request'

export interface DocCommentRecord {
  id: number
  docId: number
  text: string
  resolved: boolean
  userName: string
  resolvedBy: string | null
  resolvedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface DocSnapshotRecord {
  id: number
  docId: number
  docTitle: string | null
  label: string
  content: string
  contentHash: string
  contentLength: number
  userName: string
  createdAt: string
  updatedAt: string
}

export function fetchDocComments(docId: number) {
  return get<DocCommentRecord[]>(`/documents/${docId}/comments`)
}

export function createDocComment(docId: number, data: { text: string; userName: string }) {
  return post<DocCommentRecord>(`/documents/${docId}/comments`, data)
}

export function setDocCommentResolved(docId: number, commentId: number, data: { resolved: boolean; userName: string }) {
  return put<DocCommentRecord>(`/documents/${docId}/comments/${commentId}/resolved`, data)
}

export function deleteDocComment(docId: number, commentId: number) {
  return del(`/documents/${docId}/comments/${commentId}`)
}

export function fetchDocSnapshots(docId: number) {
  return get<DocSnapshotRecord[]>(`/documents/${docId}/snapshots`)
}

export function createDocSnapshot(docId: number, data: {
  label?: string
  docTitle?: string
  content: string
  userName: string
}) {
  return post<DocSnapshotRecord>(`/documents/${docId}/snapshots`, data)
}

export function deleteDocSnapshot(docId: number, snapshotId: number) {
  return del(`/documents/${docId}/snapshots/${snapshotId}`)
}
