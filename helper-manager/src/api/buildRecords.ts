import { get } from './request'

export type BuildStatus = 'RUNNING' | 'SUCCESS' | 'FAILED'

/** 列表项：不含完整日志，保持轻量。 */
export interface BuildRecordSummary {
  id: number
  status: BuildStatus
  triggeredBy: string | null
  durationMs: number | null
  logLineCount: number | null
  errorMessage: string | null
  startedAt: string
  finishedAt: string | null
}

/** 详情：含完整日志。 */
export interface BuildRecordDetail extends BuildRecordSummary {
  logText: string | null
}

export interface BuildRecordPage {
  items: BuildRecordSummary[]
  total: number
}

export function fetchBuildRecords(limit = 20, offset = 0) {
  return get<BuildRecordPage>(`/build/records?limit=${limit}&offset=${offset}`)
}

export function fetchBuildRecord(id: number) {
  return get<BuildRecordDetail>(`/build/records/${id}`)
}
