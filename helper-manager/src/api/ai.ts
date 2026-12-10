import { get, post } from './request'
import type { AiChatContextPayload } from '@/types/aiEditor'

export interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

export interface StreamChatOptions {
  modelId: number
  messages: ChatMessage[]
  chatContext?: AiChatContextPayload | null
  signal?: AbortSignal
  onDelta: (text: string) => void
  onReasoningDelta?: (text: string) => void
  onUsage?: (usage: TokenUsage) => void
  onDone: () => void
  onError: (err: Error) => void
}

export interface TokenUsage {
  promptTokens?: number
  completionTokens?: number
  totalTokens?: number
  reasoningTokens?: number
}

function apiBase(): string {
  return (import.meta.env.VITE_API_BASE || '') + '/api'
}

export async function streamChat(options: StreamChatOptions): Promise<void> {
  const { modelId, messages, chatContext, signal, onDelta, onReasoningDelta, onUsage, onDone, onError } = options

  try {
    const res = await fetch(`${apiBase()}/ai/chat`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({
        modelId,
        messages,
        contextKind: chatContext?.kind ?? 'document',
        docContext: chatContext?.document ?? undefined,
        homepageContext: chatContext?.homepage ?? undefined,
      }),
      signal,
    })

    if (!res.ok) {
      const body = await res.text()
      let msg = `API 错误 ${res.status}`
      try {
        const json = JSON.parse(body)
        msg = json.error?.message || json.message || msg
      } catch {
        if (body) msg += `: ${body.slice(0, 200)}`
      }
      throw new Error(msg)
    }

    if (!res.body) {
      throw new Error('响应不支持流式输出')
    }

    const reader = res.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() ?? ''

      for (const line of lines) {
        const trimmed = line.trim()
        if (!trimmed || !trimmed.startsWith('data:')) continue
        const data = trimmed.slice(5).trim()
        if (data === '[DONE]') continue
        try {
          const json = JSON.parse(data)
          const delta = json.choices?.[0]?.delta
          const reasoning = delta?.reasoning_content ?? delta?.reasoning ?? delta?.thinking_content
          const content = delta?.content
          const usage = json.usage
          if (reasoning) onReasoningDelta?.(reasoning)
          if (content) onDelta(content)
          if (usage) {
            onUsage?.({
              promptTokens: usage.prompt_tokens,
              completionTokens: usage.completion_tokens,
              totalTokens: usage.total_tokens,
              reasoningTokens: usage.completion_tokens_details?.reasoning_tokens,
            })
          }
        } catch {
          // ignore malformed chunks
        }
      }
    }

    onDone()
  } catch (err) {
    if (err instanceof Error && err.name === 'AbortError') {
      onDone()
      return
    }
    onError(err instanceof Error ? err : new Error(String(err)))
  }
}

export async function fetchCurrentUser() {
  return get<{ username: string }>('/auth/me')
}

import { getApplicableDocument } from '@/ai/parseReply'

/** @deprecated 使用 getApplicableDocument */
export function extractMarkdownFromReply(text: string): string | null {
  return getApplicableDocument(text)?.content ?? null
}
