import { reactive } from 'vue'
import { getApiBase } from '@/api/request'

/** 预览站点 origin：优先 VITE_DOCS_BASE，否则从 API 根推导（去掉末尾 /api） */
export function getSitePreviewOrigin(): string {
  const configured = (import.meta.env.VITE_DOCS_BASE as string | undefined)?.trim()
  if (configured) {
    try {
      const url = new URL(configured)
      return url.origin
    } catch {
      // 允许写成完整预览根，如 http://host/helper/
    }
    if (/^https?:\/\//i.test(configured)) {
      return configured.replace(/\/helper\/?$/i, '').replace(/\/$/, '')
    }
  }

  const apiBase = (import.meta.env.VITE_API_BASE as string | undefined)?.trim()
  if (apiBase) {
    try {
      return new URL(apiBase).origin
    } catch {
      return window.location.origin
    }
  }

  // 本地默认：后端 8080 托管构建产物
  if (import.meta.env.DEV) return 'http://localhost:8080'
  return window.location.origin
}

export function buildDocsPreviewUrl(path = '/', version?: number | string): string {
  const origin = getSitePreviewOrigin().replace(/\/$/, '')
  const normalized = path.startsWith('/') ? path : `/${path}`
  const page = normalized === '/' ? '/helper/' : `/helper${normalized}`
  const url = new URL(page, origin.endsWith('/') ? origin : `${origin}/`)
  if (version != null) url.searchParams.set('v', String(version))
  return url.toString()
}

export function guideDocPath(categoryCode: string, slug: string): string {
  return `/guide/${categoryCode}/${slug}`
}

export function homepageDocPath(filePath: string): string {
  const cleaned = filePath.replace(/\\/g, '/').replace(/^\//, '').replace(/\.md$/i, '')
  return `/${cleaned}`
}

export const SITE_PREVIEW_WINDOW_NAME = 'helper-site-preview'

type BuildEventPayload = {
  progress?: number
  message?: string
  version?: number
}

/** 执行 docs:build，通过 SSE 透传进度；resolve 返回预览 version */
export function runSiteBuild(
  handlers: { onProgress?: (progress: number, message: string) => void } = {},
): Promise<number> {
  return new Promise((resolve, reject) => {
    const es = new EventSource(`${getApiBase()}/build/events`, { withCredentials: true })
    let settled = false

    const finish = (fn: () => void) => {
      if (settled) return
      settled = true
      es.close()
      fn()
    }

    es.addEventListener('progress', (e) => {
      try {
        const data = JSON.parse((e as MessageEvent).data) as BuildEventPayload
        handlers.onProgress?.(Number(data.progress || 0), String(data.message || ''))
      } catch {}
    })

    es.addEventListener('done', (e) => {
      try {
        const data = JSON.parse((e as MessageEvent).data) as BuildEventPayload
        finish(() => resolve(Number(data.version || Date.now())))
      } catch {
        finish(() => resolve(Date.now()))
      }
    })

    es.addEventListener('error', (e) => {
      let msg = '构建失败'
      try {
        if ((e as MessageEvent).data) {
          msg = JSON.parse((e as MessageEvent).data).message || msg
        }
      } catch {}
      finish(() => reject(new Error(msg)))
    })

    es.onerror = () => {
      finish(() => reject(new Error('构建连接中断')))
    }
  })
}

type PreviewState = {
  open: boolean
  building: boolean
  progress: number
  message: string
  url: string
  error: string
  path: string
  /** 后端预览服务开关状态：关闭后 /helper/** 返回 503 */
  enabled: boolean
}

const state = reactive<PreviewState>({
  open: false,
  building: false,
  progress: 0,
  message: '',
  url: '',
  error: '',
  path: '/',
  enabled: false,
})

/** 查询/切换后端预览服务开关 */
export async function fetchPreviewEnabled(): Promise<boolean> {
  try {
    const res = await fetch(`${getApiBase()}/preview/status`, { credentials: 'include' })
    const json = await res.json()
    state.enabled = Boolean(json?.data?.enabled)
  } catch {
    // 网络异常时保持当前状态
  }
  return state.enabled
}

export async function setPreviewEnabled(enabled: boolean): Promise<boolean> {
  try {
    const res = await fetch(`${getApiBase()}/preview/status`, {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ enabled }),
    })
    const json = await res.json()
    state.enabled = Boolean(json?.data?.enabled)
    return state.enabled
  } catch {
    return state.enabled
  }
}

let activeEs: EventSource | null = null

/**
 * 触发站点构建并在弹窗内展示进度，完成后由用户手动打开预览。
 * 构建期间不打开新窗口，避免重复预览窗口堆积。
 */
export async function startPreview(path = '/'): Promise<void> {
  if (state.building) return
  state.open = true
  state.building = true
  state.progress = 0
  state.message = '准备构建...'
  state.url = ''
  state.error = ''
  state.path = path

  // 先启用预览服务，保证构建完成后页面可访问
  await setPreviewEnabled(true)

  runSiteBuild({
    onProgress: (progress, message) => {
      state.progress = progress
      if (message) state.message = message
    },
  })
    .then((version) => {
      state.building = false
      state.progress = 100
      state.url = buildDocsPreviewUrl(state.path, version)
    })
    .catch((err: Error) => {
      state.building = false
      state.error = err?.message || '构建失败'
    })
}

/** 取消等待（仅断开监听，后端构建会自行结束） */
export function cancelPreview(): void {
  state.open = false
  state.building = false
}

/** 构建完成后打开预览窗口（复用同名窗口，避免重复开窗） */
export function openResult(): void {
  if (!state.url) return
  window.open(state.url, SITE_PREVIEW_WINDOW_NAME)
}

export function useSitePreview() {
  return { state, startPreview, cancelPreview, openResult, fetchPreviewEnabled, setPreviewEnabled }
}
