import type { ActivityType } from '@/types'
import { get, post } from './request'

export interface ActivityLogRecord {
  id: number
  type: ActivityType
  summary: string
  userName: string
  docId: number | null
  docTitle: string | null
  createdAt: string
}

export interface ActivityLogPage {
  items: ActivityLogRecord[]
  total: number
}

export function fetchActivityLogs(limit = 30, offset = 0) {
  return get<ActivityLogPage>(`/activity-logs?limit=${limit}&offset=${offset}`)
}

export function createActivityLog(data: {
  type: ActivityType
  summary: string
  userName: string
  docId?: number
  docTitle?: string
}) {
  return post<ActivityLogRecord>('/activity-logs', data)
}
