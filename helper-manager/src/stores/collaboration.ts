import { defineStore } from 'pinia'
import { ref } from 'vue'
import { STORAGE_KEYS } from '@/ai/providers'
import { createActivityLog, fetchActivityLogs, type ActivityLogRecord } from '@/api/activity'
import {
  createDocComment,
  createDocSnapshot,
  deleteDocComment,
  deleteDocSnapshot,
  fetchDocComments,
  fetchDocSnapshots,
  setDocCommentResolved,
  type DocCommentRecord,
  type DocSnapshotRecord,
} from '@/api/collaboration'
import type { ActivityItem, ActivityType } from '@/types'

export type { ActivityType, ActivityItem }

export interface DocComment {
  id: number
  docId: number
  text: string
  resolved: boolean
  user: string
  resolvedBy?: string
  resolvedAt?: number
  at: number
  updatedAt?: number
}

export interface DocSnapshot {
  id: number
  docId: number
  docTitle: string
  content: string
  contentHash: string
  contentLength: number
  label: string
  user: string
  at: number
  updatedAt?: number
}

const LEGACY_COMMENTS_KEY = 'helper-collab-comments'
const LEGACY_SNAPSHOTS_KEY = 'helper-collab-snapshots'
const CACHE_COMMENTS_KEY = 'helper-collab-comments-cache'
const CACHE_SNAPSHOTS_KEY = 'helper-collab-snapshots-cache'
const RECENT_ACTIVITY_LIMIT = 30
const MAX_SNAPSHOTS_PER_DOC = 12

function load<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) as T : fallback
  } catch {
    return fallback
  }
}

function save(key: string, data: unknown) {
  localStorage.setItem(key, JSON.stringify(data))
}

function uid() {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

function toTime(value?: string | null) {
  return value ? new Date(value).getTime() : undefined
}

function mapComment(record: DocCommentRecord): DocComment {
  return {
    id: record.id,
    docId: record.docId,
    text: record.text,
    resolved: record.resolved,
    user: record.userName,
    resolvedBy: record.resolvedBy ?? undefined,
    resolvedAt: toTime(record.resolvedAt),
    at: toTime(record.createdAt) ?? Date.now(),
    updatedAt: toTime(record.updatedAt),
  }
}

function mapSnapshot(record: DocSnapshotRecord): DocSnapshot {
  return {
    id: record.id,
    docId: record.docId,
    docTitle: record.docTitle ?? '',
    content: record.content,
    contentHash: record.contentHash,
    contentLength: record.contentLength,
    label: record.label,
    user: record.userName,
    at: toTime(record.createdAt) ?? Date.now(),
    updatedAt: toTime(record.updatedAt),
  }
}

function replaceForDoc<T extends { docId: number }>(items: T[], docId: number, next: T[]) {
  return [
    ...next,
    ...items.filter(item => item.docId !== docId),
  ]
}

function mapRecord(r: ActivityLogRecord): ActivityItem {
  return {
    id: r.id,
    type: r.type,
    summary: r.summary,
    user: r.userName,
    docId: r.docId ?? undefined,
    docTitle: r.docTitle ?? undefined,
    at: new Date(r.createdAt).getTime(),
  }
}

export const useCollaborationStore = defineStore('collaboration', () => {
  const displayName = ref(localStorage.getItem(STORAGE_KEYS.displayName) || '管理员')
  const activity = ref<ActivityItem[]>([])
  const activityTotal = ref(0)
  const activityLoading = ref(false)
  const collaborationLoading = ref(false)
  const collaborationSyncing = ref(false)
  const collaborationError = ref<string | null>(null)
  const comments = ref<DocComment[]>(load(CACHE_COMMENTS_KEY, load(LEGACY_COMMENTS_KEY, [])))
  const snapshots = ref<DocSnapshot[]>(load(CACHE_SNAPSHOTS_KEY, load(LEGACY_SNAPSHOTS_KEY, [])))

  const sessionId = ref(uid())

  function setDisplayName(name: string) {
    displayName.value = name.trim() || '管理员'
    localStorage.setItem(STORAGE_KEYS.displayName, displayName.value)
  }

  function persistCollaborationCache() {
    save(CACHE_COMMENTS_KEY, comments.value)
    save(CACHE_SNAPSHOTS_KEY, snapshots.value)
  }

  function setSyncError(error: unknown, fallback = '协作数据同步失败') {
    collaborationError.value = error instanceof Error ? error.message : fallback
  }

  async function loadForDoc(docId: number) {
    collaborationLoading.value = true
    collaborationError.value = null
    try {
      const [commentRes, snapshotRes] = await Promise.all([
        fetchDocComments(docId),
        fetchDocSnapshots(docId),
      ])
      comments.value = replaceForDoc(comments.value, docId, commentRes.data.map(mapComment))
      snapshots.value = replaceForDoc(snapshots.value, docId, snapshotRes.data.map(mapSnapshot))
      persistCollaborationCache()
    } catch (error) {
      setSyncError(error)
    } finally {
      collaborationLoading.value = false
    }
  }

  async function loadRecentActivity() {
    activityLoading.value = true
    try {
      const res = await fetchActivityLogs(RECENT_ACTIVITY_LIMIT, 0)
      activity.value = res.data!.items.map(mapRecord)
      activityTotal.value = res.data!.total
    } catch {
      // 未登录或网络异常时保持当前列表
    } finally {
      activityLoading.value = false
    }
  }

  async function log(type: ActivityType, summary: string, doc?: { id: number; title: string }) {
    const optimistic: ActivityItem = {
      id: Date.now(),
      type,
      docId: doc?.id,
      docTitle: doc?.title,
      summary,
      user: displayName.value,
      at: Date.now(),
    }
    activity.value = [optimistic, ...activity.value].slice(0, RECENT_ACTIVITY_LIMIT)
    activityTotal.value += 1

    try {
      const res = await createActivityLog({
        type,
        summary,
        userName: displayName.value,
        docId: doc?.id,
        docTitle: doc?.title,
      })
      const saved = mapRecord(res.data!)
      activity.value = [
        saved,
        ...activity.value.filter(a => a.id !== optimistic.id),
      ].slice(0, RECENT_ACTIVITY_LIMIT)
    } catch {
      activity.value = activity.value.filter(a => a.id !== optimistic.id)
      activityTotal.value = Math.max(0, activityTotal.value - 1)
    }
  }

  function getCommentsForDoc(docId: number) {
    return comments.value
      .filter(c => c.docId === docId)
      .sort((a, b) => Number(a.resolved) - Number(b.resolved) || b.at - a.at)
  }

  function getSnapshotsForDoc(docId: number) {
    return snapshots.value
      .filter(s => s.docId === docId)
      .sort((a, b) => b.at - a.at)
  }

  async function addComment(docId: number, text: string, doc?: { id: number; title: string }) {
    if (!text.trim()) return null
    collaborationSyncing.value = true
    collaborationError.value = null
    try {
      const res = await createDocComment(docId, { text: text.trim(), userName: displayName.value })
      const comment = mapComment(res.data)
      comments.value = [comment, ...comments.value.filter(c => c.id !== comment.id)]
      persistCollaborationCache()
      await log('comment', `添加批注：${text.slice(0, 40)}${text.length > 40 ? '…' : ''}`, doc ?? { id: docId, title: '' })
      return comment
    } catch (error) {
      setSyncError(error, '批注保存失败')
      throw error
    } finally {
      collaborationSyncing.value = false
    }
  }

  async function toggleComment(id: number) {
    const comment = comments.value.find(x => x.id === id)
    if (!comment) return null
    collaborationSyncing.value = true
    collaborationError.value = null
    try {
      const res = await setDocCommentResolved(comment.docId, id, {
        resolved: !comment.resolved,
        userName: displayName.value,
      })
      const updated = mapComment(res.data)
      comments.value = comments.value.map(item => item.id === id ? updated : item)
      persistCollaborationCache()
      await log(
        updated.resolved ? 'comment' : 'edit',
        updated.resolved ? `解决批注：${updated.text.slice(0, 40)}` : `重新打开批注：${updated.text.slice(0, 40)}`,
        { id: updated.docId, title: '' },
      )
      return updated
    } catch (error) {
      setSyncError(error, '批注状态更新失败')
      throw error
    } finally {
      collaborationSyncing.value = false
    }
  }

  async function removeComment(id: number) {
    const comment = comments.value.find(c => c.id === id)
    if (!comment) return
    collaborationSyncing.value = true
    collaborationError.value = null
    try {
      await deleteDocComment(comment.docId, id)
      comments.value = comments.value.filter(c => c.id !== id)
      persistCollaborationCache()
      await log('comment', `删除批注：${comment.text.slice(0, 40)}`, { id: comment.docId, title: '' })
    } catch (error) {
      setSyncError(error, '批注删除失败')
      throw error
    } finally {
      collaborationSyncing.value = false
    }
  }

  async function createSnapshot(docId: number, docTitle: string, content: string, label?: string) {
    collaborationSyncing.value = true
    collaborationError.value = null
    try {
      const res = await createDocSnapshot(docId, {
        docTitle,
        content,
        label,
        userName: displayName.value,
      })
      const snapshot = mapSnapshot(res.data)
      const docSnapshots = [snapshot, ...snapshots.value.filter(s => s.docId === docId && s.id !== snapshot.id)]
        .sort((a, b) => b.at - a.at)
        .slice(0, MAX_SNAPSHOTS_PER_DOC)
      snapshots.value = [
        ...docSnapshots,
        ...snapshots.value.filter(s => s.docId !== docId),
      ]
      persistCollaborationCache()
      await log('snapshot', `创建快照「${snapshot.label}」`, { id: docId, title: docTitle })
      return snapshot
    } catch (error) {
      setSyncError(error, '快照保存失败')
      throw error
    } finally {
      collaborationSyncing.value = false
    }
  }

  async function deleteSnapshot(id: number) {
    const snapshot = snapshots.value.find(s => s.id === id)
    if (!snapshot) return
    collaborationSyncing.value = true
    collaborationError.value = null
    try {
      await deleteDocSnapshot(snapshot.docId, id)
      snapshots.value = snapshots.value.filter(s => s.id !== id)
      persistCollaborationCache()
      await log('snapshot', `删除快照「${snapshot.label}」`, { id: snapshot.docId, title: snapshot.docTitle })
    } catch (error) {
      setSyncError(error, '快照删除失败')
      throw error
    } finally {
      collaborationSyncing.value = false
    }
  }

  function exportCollaborationData() {
    return JSON.stringify({
      exportedAt: new Date().toISOString(),
      displayName: displayName.value,
      activity: activity.value,
      activityTotal: activityTotal.value,
      comments: comments.value,
      snapshots: snapshots.value.map(s => ({ ...s, content: `[${s.content.length} chars]` })),
      cacheKeys: {
        comments: CACHE_COMMENTS_KEY,
        snapshots: CACHE_SNAPSHOTS_KEY,
      },
    }, null, 2)
  }

  return {
    displayName,
    sessionId,
    activity,
    activityTotal,
    activityLoading,
    collaborationLoading,
    collaborationSyncing,
    collaborationError,
    comments,
    snapshots,
    setDisplayName,
    loadForDoc,
    loadRecentActivity,
    log,
    getCommentsForDoc,
    getSnapshotsForDoc,
    addComment,
    toggleComment,
    removeComment,
    createSnapshot,
    deleteSnapshot,
    exportCollaborationData,
  }
})
