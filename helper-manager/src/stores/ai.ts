import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { PROVIDERS, STORAGE_KEYS, type ProviderId } from '@/ai/providers'
import { QUICK_PROMPTS } from '@/ai/systemPrompt'
import { streamChat, type ChatMessage, type TokenUsage } from '@/api/ai'
import type { AiChatContextPayload } from '@/types/aiEditor'
import {
  fetchAiModels,
  createAiModel,
  updateAiModel,
  deleteAiModel,
  fetchAiSkills,
  type AiModelRecord,
  type AiSkillRecord,
} from '@/api/aiModels'
import { getApplicableDocument, type ParsedDocument } from '@/ai/parseReply'

export type SavedModel = AiModelRecord

export interface UiMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  reasoning?: string
  targetId?: string
  targetLabel?: string
  usage?: TokenUsage
  durationMs?: number
  contextTokens?: number
  compacted?: boolean
  streaming?: boolean
  createdAt: number
}

const ACTIVE_MODEL_KEY = 'helper-ai-active-model'
const SIDEBAR_WIDTH_KEY = 'helper-ai-sidebar-width'
const CONTEXT_BUDGET_KEY = 'helper-ai-context-budget'
const MIN_SIDEBAR_WIDTH = 280
const DEFAULT_SIDEBAR_WIDTH = 352
const DEFAULT_CONTEXT_BUDGET = 200_000

function uid() {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

function clampSidebarWidth(w: number) {
  const max = Math.floor(window.innerWidth * 0.3)
  return Math.min(max, Math.max(MIN_SIDEBAR_WIDTH, w))
}

export const useAiStore = defineStore('ai', () => {
  const skills = ref<AiSkillRecord[]>([])
  const sidebarOpen = ref(localStorage.getItem(STORAGE_KEYS.sidebarOpen) !== 'false')
  const activeTab = ref<'chat' | 'collab' | 'settings'>('chat')

  const savedModels = ref<SavedModel[]>([])
  const modelsLoaded = ref(false)
  const activeModelId = ref<number | null>(
    Number(localStorage.getItem(ACTIVE_MODEL_KEY)) || null,
  )
  const sidebarWidth = ref(
    clampSidebarWidth(Number(localStorage.getItem(SIDEBAR_WIDTH_KEY)) || DEFAULT_SIDEBAR_WIDTH),
  )
  const contextBudget = ref(Number(localStorage.getItem(CONTEXT_BUDGET_KEY)) || DEFAULT_CONTEXT_BUDGET)

  const messages = ref<UiMessage[]>([])
  const streaming = ref(false)
  const error = ref<string | null>(null)
  let abortController: AbortController | null = null

  const activeModel = computed(() =>
    savedModels.value.find(m => m.id === activeModelId.value) ?? savedModels.value[0] ?? null,
  )

  const configured = computed(() => Boolean(activeModel.value?.hasApiKey))
  const currentContextTokens = computed(() => {
    const last = [...messages.value].reverse().find(m => m.role === 'assistant' && (m.usage || m.contextTokens))
    return last?.usage?.promptTokens ?? last?.contextTokens ?? 0
  })

  async function loadSkills() {
    try {
      const res = await fetchAiSkills()
      skills.value = res.data ?? []
    } catch {
      skills.value = []
    }
  }

  async function loadModels() {
    try {
      localStorage.removeItem('helper-ai-saved-models')
      localStorage.removeItem('helper-ai-keys')
      const res = await fetchAiModels()
      savedModels.value = res.data ?? []
      modelsLoaded.value = true
      if (savedModels.value.length) {
        const exists = savedModels.value.some(m => m.id === activeModelId.value)
        if (!exists) {
          activeModelId.value = savedModels.value[0]!.id
          localStorage.setItem(ACTIVE_MODEL_KEY, String(activeModelId.value))
        }
      } else {
        activeModelId.value = null
        localStorage.removeItem(ACTIVE_MODEL_KEY)
      }
    } catch {
      modelsLoaded.value = true
    }
  }

  function setSidebarOpen(open: boolean) {
    sidebarOpen.value = open
    localStorage.setItem(STORAGE_KEYS.sidebarOpen, String(open))
  }

  function setSidebarWidth(w: number) {
    sidebarWidth.value = clampSidebarWidth(w)
    localStorage.setItem(SIDEBAR_WIDTH_KEY, String(sidebarWidth.value))
  }

  function clampSidebarToViewport() {
    sidebarWidth.value = clampSidebarWidth(sidebarWidth.value)
  }

  function setContextBudget(value: number) {
    const next = Math.max(8_000, Math.min(1_500_000, Math.round(value || DEFAULT_CONTEXT_BUDGET)))
    contextBudget.value = next
    localStorage.setItem(CONTEXT_BUDGET_KEY, String(next))
  }

  function selectModel(id: number) {
    if (savedModels.value.some(m => m.id === id)) {
      activeModelId.value = id
      localStorage.setItem(ACTIVE_MODEL_KEY, String(id))
    }
  }

  async function addModel(data: {
    id?: number
    label: string
    providerId: ProviderId
    model: string
    baseUrl: string
    apiKey?: string
    contextWindow?: number
  }) {
    if (data.id) {
      const payload: Parameters<typeof updateAiModel>[1] = {
        label: data.label,
        providerId: data.providerId,
        model: data.model,
        baseUrl: data.baseUrl,
        contextWindow: data.contextWindow,
      }
      if (data.apiKey?.trim()) {
        payload.apiKey = data.apiKey.trim()
      }
      const res = await updateAiModel(data.id, payload)
      const updated = res.data!
      const idx = savedModels.value.findIndex(m => m.id === updated.id)
      if (idx >= 0) savedModels.value[idx] = updated
      activeModelId.value = updated.id
      localStorage.setItem(ACTIVE_MODEL_KEY, String(updated.id))
      return
    }

    if (!data.apiKey?.trim()) {
      throw new Error('请填写 API 密钥')
    }
    const res = await createAiModel({
      label: data.label,
      providerId: data.providerId,
      model: data.model,
      baseUrl: data.baseUrl,
      apiKey: data.apiKey.trim(),
      contextWindow: data.contextWindow,
    })
    const created = res.data!
    savedModels.value = [created, ...savedModels.value]
    activeModelId.value = created.id
    localStorage.setItem(ACTIVE_MODEL_KEY, String(created.id))
  }

  async function removeModel(id: number) {
    await deleteAiModel(id)
    savedModels.value = savedModels.value.filter(m => m.id !== id)
    if (activeModelId.value === id) {
      activeModelId.value = savedModels.value[0]?.id ?? null
      if (activeModelId.value) localStorage.setItem(ACTIVE_MODEL_KEY, String(activeModelId.value))
      else localStorage.removeItem(ACTIVE_MODEL_KEY)
    }
  }

  function clearChat() {
    messages.value = []
    error.value = null
  }

  function estimateTokens(text: string) {
    return Math.ceil((text || '').length / 3)
  }

  function stripHeavyBlocks(content: string) {
    return content
      .replace(/<document\b[^>]*>[\s\S]*?<\/document>/gi, '<document omitted="true" />')
      .replace(/```[\s\S]{1600,}?```/g, '```omitted```')
      .trim()
  }

  function sanitizeHistoryMessage(message: UiMessage): ChatMessage | null {
    const content = stripHeavyBlocks(message.content)
    if (!content) return null
    const compact = content.length > 6000 ? `${content.slice(0, 6000)}\n\n[history truncated]` : content
    return { role: message.role, content: compact }
  }

  function estimatePayloadTokens(chatMessages: ChatMessage[], chatContext?: AiChatContextPayload | null) {
    return estimateTokens(JSON.stringify({ messages: chatMessages, chatContext }))
  }

  function compactHistory(auto = false) {
    const stable = messages.value.filter(message => !message.streaming)
    if (stable.length <= 8) return false
    const older = stable.slice(0, -6)
    const tailIds = new Set(stable.slice(-6).map(message => message.id))
    const summary = older
      .map(message => `${message.role === 'user' ? 'User' : 'Assistant'}: ${stripHeavyBlocks(message.content).slice(0, 600)}`)
      .join('\n')
      .slice(0, 6000)
    messages.value = [
      {
        id: uid(),
        role: 'user',
        content: `${auto ? '自动' : '手动'}压缩的历史上下文摘要：\n${summary}`,
        compacted: true,
        createdAt: Date.now(),
      },
      ...messages.value.filter(message => message.streaming || tailIds.has(message.id)),
    ]
    return true
  }

  function stopStreaming() {
    abortController?.abort()
    abortController = null
    streaming.value = false
    const last = messages.value[messages.value.length - 1]
    if (last?.streaming) last.streaming = false
  }

  async function sendMessage(userText: string, chatContext?: AiChatContextPayload | null) {
    const trimmedText = userText.trim()
    if (!trimmedText || streaming.value) return
    if (trimmedText === '/compact') {
      compactHistory(false)
      return
    }
    const model = activeModel.value
    if (!model) {
      error.value = '请先添加模型'
      return
    }

    error.value = null
    const userMsg: UiMessage = { id: uid(), role: 'user', content: trimmedText, createdAt: Date.now() }
    const startedAt = Date.now()
    const assistantMsg: UiMessage = {
      id: uid(),
      role: 'assistant',
      content: '',
      reasoning: '',
      targetId: chatContext?.target?.id,
      targetLabel: chatContext?.target?.label,
      streaming: true,
      createdAt: Date.now(),
    }
    messages.value.push(userMsg, assistantMsg)

    let chatMessages: ChatMessage[] = messages.value
      .filter(m => m.id !== assistantMsg.id && !m.streaming)
      .map(sanitizeHistoryMessage)
      .filter((message): message is ChatMessage => Boolean(message))

    if (estimatePayloadTokens(chatMessages, chatContext) > contextBudget.value * 0.85 && compactHistory(true)) {
      chatMessages = messages.value
        .filter(m => m.id !== assistantMsg.id && !m.streaming)
        .map(sanitizeHistoryMessage)
        .filter((message): message is ChatMessage => Boolean(message))
    }
    assistantMsg.contextTokens = estimatePayloadTokens(chatMessages, chatContext)

    streaming.value = true
    abortController = new AbortController()

    await streamChat({
      modelId: model.id,
      messages: chatMessages,
      chatContext,
      signal: abortController.signal,
      onDelta: (text) => {
        const msg = messages.value.find(m => m.id === assistantMsg.id)
        if (msg) msg.content += text
      },
      onReasoningDelta: (text) => {
        const msg = messages.value.find(m => m.id === assistantMsg.id)
        if (msg) msg.reasoning = `${msg.reasoning ?? ''}${text}`
      },
      onUsage: (usage) => {
        const msg = messages.value.find(m => m.id === assistantMsg.id)
        if (msg) {
          msg.usage = usage
          if (usage.promptTokens) msg.contextTokens = usage.promptTokens
        }
      },
      onDone: () => {
        const msg = messages.value.find(m => m.id === assistantMsg.id)
        if (msg) {
          msg.streaming = false
          msg.durationMs = Date.now() - startedAt
        }
        streaming.value = false
        abortController = null
      },
      onError: (err) => {
        const msg = messages.value.find(m => m.id === assistantMsg.id)
        if (msg) {
          msg.content = msg.content || `请求失败：${err.message}`
          msg.streaming = false
          msg.durationMs = Date.now() - startedAt
        }
        error.value = err.message
        streaming.value = false
        abortController = null
      },
    })
  }

  function getLastApplicableDocument(): ParsedDocument | null {
    const lastAssistant = [...messages.value].reverse().find(m => m.role === 'assistant' && m.content)
    return lastAssistant ? getApplicableDocument(lastAssistant.content) : null
  }

  return {
    skills,
    quickPrompts: QUICK_PROMPTS,
    providers: PROVIDERS,
    sidebarOpen,
    sidebarWidth,
    contextBudget,
    currentContextTokens,
    MIN_SIDEBAR_WIDTH,
    activeTab,
    savedModels,
    modelsLoaded,
    activeModelId,
    activeModel,
    configured,
    messages,
    streaming,
    error,
    loadSkills,
    loadModels,
    setSidebarOpen,
    setSidebarWidth,
    clampSidebarToViewport,
    setContextBudget,
    selectModel,
    addModel,
    removeModel,
    clearChat,
    compactHistory,
    stopStreaming,
    sendMessage,
    getLastApplicableDocument,
  }
})
