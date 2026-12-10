import type { ProviderId } from '@/ai/providers'
import { get, post, put, del } from './request'

export interface AiModelRecord {
  id: number
  label: string
  providerId: ProviderId
  model: string
  baseUrl: string
  contextWindow?: number
  sortOrder?: number
  apiKeyMask?: string
  hasApiKey: boolean
}

export interface AiSkillRecord {
  id: string
  name: string
}

export function fetchAiModels() {
  return get<AiModelRecord[]>('/ai/models')
}

export function createAiModel(data: {
  label: string
  providerId: ProviderId
  model: string
  baseUrl: string
  apiKey: string
  contextWindow?: number
}) {
  return post<AiModelRecord>('/ai/models', data)
}

export function updateAiModel(id: number, data: {
  label?: string
  providerId?: ProviderId
  model?: string
  baseUrl?: string
  apiKey?: string
  contextWindow?: number
}) {
  return put<AiModelRecord>(`/ai/models/${id}`, data)
}

export function deleteAiModel(id: number) {
  return del(`/ai/models/${id}`)
}

export function fetchAiSkills() {
  return get<AiSkillRecord[]>('/ai/skills')
}
