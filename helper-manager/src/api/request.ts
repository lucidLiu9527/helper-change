import type { Result } from '@/types'

const BASE = (import.meta.env.VITE_API_BASE || '') + '/api'

export class ApiError extends Error {
  code: number
  constructor(message: string, code: number) {
    super(message)
    this.code = code
  }
}

async function request<T>(url: string, options?: RequestInit): Promise<Result<T>> {
  const headers: Record<string, string> = {
    ...(options?.headers as Record<string, string> | undefined),
  }

  const res = await fetch(`${BASE}${url}`, {
    ...options,
    headers,
    credentials: 'include',
  })

  if (res.status === 401 || res.status === 403) {
    throw new ApiError('未授权，请重新登录', res.status)
  }

  if (!res.ok) {
    throw new ApiError(`请求失败 (${res.status})`, res.status)
  }

  const json = await res.json() as Result<T>
  if (json.code !== 200) {
    throw new ApiError(json.message || '操作失败', json.code)
  }
  return json
}

function get<T>(url: string): Promise<Result<T>> {
  return request<T>(url)
}

function post<T>(url: string, data?: unknown): Promise<Result<T>> {
  return request<T>(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: data !== undefined ? JSON.stringify(data) : undefined
  })
}

function put<T>(url: string, data?: unknown): Promise<Result<T>> {
  return request<T>(url, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: data !== undefined ? JSON.stringify(data) : undefined
  })
}

function del<T = void>(url: string): Promise<Result<T>> {
  return request<T>(url, { method: 'DELETE' })
}

function upload<T>(url: string, formData: FormData): Promise<Result<T>> {
  return request<T>(url, { method: 'POST', body: formData })
}

export function getApiBase(): string {
  return BASE
}

export { get, post, put, del, upload }
