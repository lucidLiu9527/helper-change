<script setup lang="ts">
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useAiStore, type SavedModel } from '@/stores/ai'
import { useCollaborationStore } from '@/stores/collaboration'
import { PROVIDERS, type ProviderId } from '@/ai/providers'
import { getApplicableDocument, getApplicableDocuments, type ParsedDocument } from '@/ai/parseReply'
import type { AiEditorContext, AiFileTarget } from '@/types/aiEditor'
import { buildChatContextPayload } from '@/utils/aiContext'
import { getQuickPromptsForKind, getAiPanelTitle } from '@/ai/homepagePrompt'
import { QUICK_PROMPTS } from '@/ai/systemPrompt'
import AiModelDialog from './AiModelDialog.vue'
import AiMessageContent from './AiMessageContent.vue'
import ActivityLogList from './ActivityLogList.vue'
import ActivityLogModal from './ActivityLogModal.vue'
import {
  Bot, Settings, Users, Square, Trash2, Sparkles,
  ChevronRight, Check, Copy, RotateCcw, MessageSquare,
  Camera, Clock, X, User, ChevronDown, ChevronUp, Plus, Pencil, Info,
  AtSign, Hash, Image, ArrowUp,
} from 'lucide-vue-next'
import { toast } from 'vue-sonner'

const props = defineProps<{
  content: string
  context: AiEditorContext
  fileTargets?: AiFileTarget[]
}>()

const emit = defineEmits<{
  (e: 'propose-change', value: ParsedDocument | string, targetLabel?: string, targetId?: string, targetContent?: string, options?: { silent?: boolean }): void
  (e: 'open-file-target', targetId: string): void
  (e: 'close'): void
}>()

const ai = useAiStore()
const collab = useCollaborationStore()

const input = ref('')
const chatEndRef = ref<HTMLDivElement>()
const composerInputRef = ref<HTMLDivElement>()
const newComment = ref('')
const snapshotLabel = ref('')
const showModelMenu = ref(false)
const showModelDialog = ref(false)
const showActivityModal = ref(false)
const showTargetMenu = ref(false)
const showContextMenu = ref(false)
const contextDraft = ref('')
const editingModel = ref<SavedModel | null>(null)
const resizing = ref(false)
const stagedReviewKeys = ref(new Set<string>())
const now = ref(Date.now())
let clockTimer: number | null = null

const enableCollab = computed(() => props.context.kind === 'document' && Boolean(props.context.entityId))
const panelTitle = computed(() => getAiPanelTitle(props.context.kind))
const quickPrompts = computed(() => getQuickPromptsForKind(props.context.kind) ?? QUICK_PROMPTS)
const canUseAi = computed(() => Boolean(props.context.title || props.context.fileName || props.context.entityId))

const docImageContext = computed(() => {
  if (props.context.kind !== 'document' || !props.context.entityId) return undefined
  return {
    categoryCode: props.context.categoryCode,
    docId: props.context.entityId,
  }
})

const docComments = computed(() =>
  props.context.entityId ? collab.getCommentsForDoc(props.context.entityId) : [],
)
const docSnapshots = computed(() =>
  props.context.entityId ? collab.getSnapshotsForDoc(props.context.entityId) : [],
)

const providerModels = computed(() => ai.savedModels.filter(m => m.providerId !== 'custom'))
const customModels = computed(() => ai.savedModels.filter(m => m.providerId === 'custom'))
const contextPercent = computed(() => Math.min(100, Math.round((ai.currentContextTokens / ai.contextBudget) * 100)))
const contextRingStyle = computed(() => ({
  '--ai-context-percent': `${contextPercent.value}%`,
}))
const currentTarget = computed<AiFileTarget>(() => {
  const fromList = props.fileTargets?.find(target => target.current)
  return {
    id: fromList?.id ?? `current:${props.context.kind}:${props.context.entityId ?? props.context.filePath ?? props.context.title ?? 'untitled'}`,
    label: fromList?.label ?? props.context.filePath ?? props.context.fileName ?? props.context.title ?? '当前文件',
    title: fromList?.title ?? props.context.title,
    fileName: fromList?.fileName ?? props.context.fileName,
    filePath: fromList?.filePath ?? props.context.filePath,
    fileType: fromList?.fileType ?? props.context.fileType,
    content: props.content,
    current: true,
  }
})
const selectedTarget = ref<AiFileTarget | null>(null)
const targetOptions = computed(() => {
  const map = new Map<string, AiFileTarget>()
  const current = currentTarget.value
  map.set(current.id, current)
  for (const target of props.fileTargets ?? []) {
    map.set(target.id, target.current ? { ...target, content: props.content } : target)
  }
  return [...map.values()]
})
const activeTarget = computed(() => selectedTarget.value ?? currentTarget.value)

function escapeRegExp(value: string) {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
}

function getMentionedTargets(text: string) {
  const hits = new Map<string, { index: number; target: AiFileTarget }>()
  for (const target of targetOptions.value) {
    const names = [target.label, target.filePath, target.fileName].filter(Boolean) as string[]
    for (const name of names) {
      const pattern = new RegExp(`@${escapeRegExp(name)}(?=\\s|$)`)
      const match = text.match(pattern)
      if (!match || match.index == null) continue
      const current = hits.get(target.id)
      if (!current || match.index < current.index) {
        hits.set(target.id, { index: match.index, target })
      }
    }
  }
  return [...hits.values()]
    .sort((a, b) => a.index - b.index)
    .map(hit => hit.target)
}

function getMentionedTargetHits(text: string) {
  const hits: Array<{ index: number; length: number; target: AiFileTarget; marker: string }> = []
  for (const target of targetOptions.value) {
    const names = [...new Set([target.label, target.filePath, target.fileName].filter(Boolean) as string[])]
      .sort((a, b) => b.length - a.length)
    for (const name of names) {
      const pattern = new RegExp(`@${escapeRegExp(name)}(?=\\s|$)`, 'g')
      let match: RegExpExecArray | null
      while ((match = pattern.exec(text)) !== null) {
        hits.push({ index: match.index, length: match[0].length, target, marker: match[0] })
      }
    }
  }
  return hits
    .sort((a, b) => a.index - b.index || b.length - a.length)
    .filter((hit, index, list) => {
      const previous = list.slice(0, index).find(item =>
        hit.index >= item.index && hit.index < item.index + item.length,
      )
      return !previous
    })
}

function targetMarker(target: AiFileTarget) {
  return `@${target.label}`
}

function targetDisplayName(target: AiFileTarget) {
  return target.fileName || target.label.replace(/\\/g, '/').split('/').pop() || target.label
}

function userMessageParts(text: string) {
  const hits = getMentionedTargetHits(text)
  if (!hits.length) return [{ type: 'text' as const, text }]

  const parts: Array<
    | { type: 'text'; text: string }
    | { type: 'target'; text: string; target: AiFileTarget }
  > = []
  let cursor = 0
  for (const hit of hits) {
    if (hit.index > cursor) {
      parts.push({ type: 'text', text: text.slice(cursor, hit.index) })
    }
    parts.push({ type: 'target', text: hit.marker, target: hit.target })
    cursor = hit.index + hit.length
  }
  if (cursor < text.length) {
    parts.push({ type: 'text', text: text.slice(cursor) })
  }
  return parts
}

function providerIcon(id: ProviderId) {
  const map: Record<ProviderId, string> = {
    deepseek: 'D',
    glm: 'G',
    'glm-coding-plan': 'CP',
    kimi: 'K',
    custom: '★',
  }
  return map[id] ?? '?'
}

function providerName(id: ProviderId) {
  return PROVIDERS[id]?.name ?? id
}

function formatTokenCount(value?: number) {
  if (!value) return '0'
  if (value >= 1_000_000) return `${(value / 1_000_000).toFixed(value >= 10_000_000 ? 0 : 1)}M`
  if (value >= 1_000) return `${(value / 1_000).toFixed(value >= 10_000 ? 0 : 1)}K`
  return String(value)
}

function formatDuration(ms?: number) {
  if (!ms) return ''
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(ms < 10_000 ? 1 : 0)}s`
}

function displayDuration(msg: { createdAt: number; durationMs?: number; streaming?: boolean }) {
  return formatDuration(msg.durationMs ?? (msg.streaming ? now.value - msg.createdAt : undefined))
}

function formatUsage(msg: { usage?: { promptTokens?: number; completionTokens?: number; totalTokens?: number; reasoningTokens?: number }; contextTokens?: number }) {
  const total = msg.usage?.totalTokens
  const prompt = msg.usage?.promptTokens ?? msg.contextTokens
  const completion = msg.usage?.completionTokens
  if (total) return `${formatTokenCount(total)} tokens`
  if (prompt || completion) return `${formatTokenCount((prompt ?? 0) + (completion ?? 0))} tokens`
  return ''
}

function applyContextBudget(value?: number) {
  const next = value ?? Number(contextDraft.value)
  if (!Number.isFinite(next) || next <= 0) {
    toast.info('请输入有效的上下文大小')
    return
  }
  ai.setContextBudget(next)
  contextDraft.value = String(ai.contextBudget)
  showContextMenu.value = false
}

function openMentionedTarget(target: AiFileTarget) {
  emit('open-file-target', target.id)
}

function nodeRawText(node: Node): string {
  if (node.nodeType === Node.TEXT_NODE) return node.textContent ?? ''
  if (node instanceof HTMLElement && node.dataset.aiFileTarget) return node.dataset.marker ?? ''
  return [...node.childNodes].map(nodeRawText).join('')
}

function syncInputFromComposer() {
  input.value = composerInputRef.value ? nodeRawText(composerInputRef.value) : input.value
}

function getComposerCaretIndex() {
  const root = composerInputRef.value
  const selection = window.getSelection()
  if (!root || !selection || selection.rangeCount === 0) return input.value.length
  const range = selection.getRangeAt(0)
  let total = 0
  let found = false

  function walk(node: Node) {
    if (found) return
    if (node === range.startContainer) {
      if (node.nodeType === Node.TEXT_NODE) {
        total += range.startOffset
      }
      found = true
      return
    }
    if (node.nodeType === Node.TEXT_NODE) {
      total += node.textContent?.length ?? 0
      return
    }
    if (node instanceof HTMLElement && node.dataset.aiFileTarget) {
      total += node.dataset.marker?.length ?? 0
      return
    }
    for (const child of node.childNodes) walk(child)
  }

  walk(root)
  return found ? total : input.value.length
}

function setComposerCaretIndex(index: number) {
  const root = composerInputRef.value
  if (!root) return
  const editorRoot = root
  const selection = window.getSelection()
  if (!selection) return
  let remaining = Math.max(0, index)
  let targetNode: Node = editorRoot
  let targetOffset = editorRoot.childNodes.length

  function walk(node: Node): boolean {
    if (node.nodeType === Node.TEXT_NODE) {
      const len = node.textContent?.length ?? 0
      if (remaining <= len) {
        targetNode = node
        targetOffset = remaining
        return true
      }
      remaining -= len
      return false
    }
    if (node instanceof HTMLElement && node.dataset.aiFileTarget) {
      const len = node.dataset.marker?.length ?? 0
      const parent = node.parentElement ?? editorRoot
      const offset = [...parent.childNodes].indexOf(node)
      if (remaining <= len) {
        targetNode = parent
        targetOffset = offset
        return true
      }
      remaining -= len
      targetNode = parent
      targetOffset = offset + 1
      return false
    }
    for (const child of node.childNodes) {
      if (walk(child)) return true
    }
    return false
  }

  walk(editorRoot)
  const range = document.createRange()
  range.setStart(targetNode, targetOffset)
  range.collapse(true)
  selection.removeAllRanges()
  selection.addRange(range)
}

function renderComposerFromInput(cursorIndex = input.value.length) {
  const root = composerInputRef.value
  if (!root) return
  const text = input.value
  const hits = getMentionedTargetHits(text)
  root.innerHTML = ''

  let cursor = 0
  for (const hit of hits) {
    if (hit.index > cursor) {
      root.appendChild(document.createTextNode(text.slice(cursor, hit.index)))
    }
    const chip = document.createElement('span')
    chip.className = 'ai-composer-file-chip'
    chip.contentEditable = 'false'
    chip.dataset.aiFileTarget = hit.target.id
    chip.dataset.marker = hit.marker
    chip.title = hit.target.filePath || hit.target.label
    chip.textContent = targetDisplayName(hit.target)
    root.appendChild(chip)
    cursor = hit.index + hit.length
  }
  if (cursor < text.length) {
    root.appendChild(document.createTextNode(text.slice(cursor)))
  }
  setComposerCaretIndex(cursorIndex)
}

const sidebarStyle = computed(() => ({ width: `${ai.sidebarWidth}px` }))

watch(() => ai.messages.length, () => {
  nextTick(() => chatEndRef.value?.scrollIntoView({ behavior: 'smooth' }))
})

watch(targetOptions, (targets) => {
  if (selectedTarget.value && !targets.some(target => target.id === selectedTarget.value?.id)) {
    selectedTarget.value = null
  }
})

watch(
  () => ai.messages.map(message => `${message.id}:${message.content.length}:${message.streaming ? 1 : 0}`).join('|'),
  () => {
    const message = [...ai.messages].reverse().find(item => item.role === 'assistant' && item.content)
    if (!message) return
    const docs = getApplicableDocuments(message.content)
    docs.forEach((doc, index) => {
      const key = `${message.id}:${index}:${doc.file ?? ''}`
      if (stagedReviewKeys.value.has(key)) return
      stagedReviewKeys.value.add(key)
      stageDocumentForReview(message, doc, { silent: true })
    })
  },
)

function buildDocMeta() {
  if (!props.context.entityId) return undefined
  return { id: props.context.entityId, title: props.context.title || props.context.fileName || '' }
}

async function handleSend() {
  syncInputFromComposer()
  const text = input.value.trim()
  if (!text) return
  if (text === '/compact') {
    input.value = ''
    renderComposerFromInput(0)
    const compacted = ai.compactHistory(false)
    toast.info(compacted ? '已压缩历史上下文' : '当前上下文无需压缩')
    return
  }
  if (!ai.configured) {
    showModelDialog.value = true
    toast.info('请先添加模型')
    return
  }
  input.value = ''
  renderComposerFromInput(0)
  showTargetMenu.value = false
  const mentionedTargets = getMentionedTargets(text)
  const singleMentionedTarget = mentionedTargets.length === 1 ? mentionedTargets[0] : null
  const target = singleMentionedTarget ?? activeTarget.value
  const relatedTargets = mentionedTargets.length ? mentionedTargets : [target]
  await ai.sendMessage(text, buildChatContextPayload(props.context, props.content, singleMentionedTarget ? target : null, relatedTargets))
  collab.log('ai', `AI 对话：${text.slice(0, 50)}${text.length > 50 ? '…' : ''}`, buildDocMeta())
}

function handleQuickPrompt(prompt: string) {
  input.value = prompt
  renderComposerFromInput(input.value.length)
  handleSend()
}

function applyLastMarkdown() {
  const last = [...ai.messages].reverse().find(message =>
    message.role === 'assistant' && getApplicableDocuments(message.content).length,
  )
  if (!last) {
    toast.info('未在回复中找到 <document> 文档块，请让 AI 按格式输出或手动复制')
    return
  }
  applyAllMarkdownFromMessage(last)
}

function normalizeTargetName(value?: string) {
  return (value ?? '').replace(/\\/g, '/').split('/').pop()?.toLowerCase() ?? ''
}

function findTargetForDocument(doc: ParsedDocument, message: { targetId?: string }) {
  if (doc.file) {
    const exact = targetOptions.value.find(item =>
      item.filePath === doc.file || item.fileName === doc.file || item.label === doc.file,
    )
    if (exact) return exact
    const name = normalizeTargetName(doc.file)
    const byName = targetOptions.value.find(item =>
      normalizeTargetName(item.filePath) === name
      || normalizeTargetName(item.fileName) === name
      || normalizeTargetName(item.label) === name,
    )
    if (byName) return byName
  }
  return targetOptions.value.find(item => item.id === message.targetId) ?? activeTarget.value
}

function applyMarkdownFromMessage(message: { content: string; targetId?: string; targetLabel?: string }, index = 0) {
  const docs = getApplicableDocuments(message.content)
  const doc = docs[index]
  if (!doc?.content) {
    toast.info('未在回复中找到 <document> 文档块')
    return
  }
  stageDocumentForReview(message, doc)
}

function stageDocumentForReview(
  message: { targetId?: string; targetLabel?: string },
  doc: ParsedDocument,
  options: { silent?: boolean } = {},
) {
  const target = findTargetForDocument(doc, message)
  emit('propose-change', doc, doc.file || message.targetLabel || target.label, target.id, target.content, options)
  collab.log('apply', `提交 AI 变更审查（${doc.mode}）`, buildDocMeta())
  if (!options.silent) {
    toast.success('已生成变更审查，请在右侧预览区接受或拒绝')
  }
}

function applyAllMarkdownFromMessage(message: { content: string; targetId?: string; targetLabel?: string }) {
  const docs = getApplicableDocuments(message.content)
  if (!docs.length) {
    toast.info('未在回复中找到 <document> 文档块')
    return
  }
  for (const doc of docs) {
    stageDocumentForReview(message, doc, { silent: true })
  }
  collab.log('apply', `提交 AI 批量变更审查（${docs.length} 个文件）`, buildDocMeta())
  toast.success(`已生成 ${docs.length} 个文件的变更审查`)
}

function selectTarget(target: AiFileTarget) {
  selectedTarget.value = target.current ? null : target
  showTargetMenu.value = false
  syncInputFromComposer()
  const marker = `${targetMarker(target)} `
  const start = getComposerCaretIndex()
  const end = start
  const before = input.value.slice(0, start)
  const after = input.value.slice(end)
  const atStart = before.lastIndexOf('@')
  const tokenStart = atStart >= 0 && !/\s/.test(before.slice(atStart + 1)) ? atStart : start
  input.value = `${input.value.slice(0, tokenStart)}${marker}${after}`
  const cursor = tokenStart + marker.length
  nextTick(() => {
    composerInputRef.value?.focus()
    renderComposerFromInput(cursor)
  })
}

function handleComposerInput() {
  syncInputFromComposer()
  const pos = getComposerCaretIndex()
  const before = input.value.slice(0, pos)
  if (/@[^\s@]*$/.test(before) && targetOptions.value.length > 1) {
    showTargetMenu.value = true
  }
}

function removeAdjacentComposerChip(direction: 'backward' | 'forward') {
  const root = composerInputRef.value
  const selection = window.getSelection()
  if (!root || !selection || selection.rangeCount === 0 || !selection.isCollapsed) return false
  const range = selection.getRangeAt(0)
  let node: Node | null = null

  if (range.startContainer === root) {
    node = root.childNodes[direction === 'backward' ? range.startOffset - 1 : range.startOffset] ?? null
  } else if (range.startContainer.nodeType === Node.TEXT_NODE) {
    const text = range.startContainer.textContent ?? ''
    const atEdge = direction === 'backward' ? range.startOffset === 0 : range.startOffset === text.length
    if (atEdge) {
      node = direction === 'backward'
        ? range.startContainer.previousSibling
        : range.startContainer.nextSibling
    }
  }

  if (!(node instanceof HTMLElement) || !node.dataset.aiFileTarget) return false
  node.remove()
  syncInputFromComposer()
  return true
}

function handleComposerKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey && !event.ctrlKey && !event.metaKey && !event.altKey) {
    event.preventDefault()
    handleSend()
    return
  }
  if (event.key === 'Backspace' && removeAdjacentComposerChip('backward')) {
    event.preventDefault()
    return
  }
  if (event.key === 'Delete' && removeAdjacentComposerChip('forward')) {
    event.preventDefault()
  }
}

function handleComposerPaste(event: ClipboardEvent) {
  event.preventDefault()
  const text = event.clipboardData?.getData('text/plain') ?? ''
  document.execCommand('insertText', false, text)
  handleComposerInput()
}

function handleComposerClick(event: MouseEvent) {
  const chip = (event.target as HTMLElement | null)?.closest<HTMLElement>('.ai-composer-file-chip')
  const targetId = chip?.dataset.aiFileTarget
  if (!targetId) return
  const target = targetOptions.value.find(item => item.id === targetId)
  if (target) openMentionedTarget(target)
}

function copyLastReply() {
  const last = [...ai.messages].reverse().find(m => m.role === 'assistant')
  if (!last?.content) return
  navigator.clipboard.writeText(last.content)
  toast.success('已复制')
}

async function createSnapshot() {
  if (!props.context.entityId) return
  try {
    await collab.createSnapshot(
      props.context.entityId,
      props.context.title || '未命名',
      props.content,
      snapshotLabel.value || undefined,
    )
    snapshotLabel.value = ''
    toast.success('快照已同步保存')
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '快照保存失败')
  }
}

function restoreSnapshot(content: string) {
  emit('propose-change', content)
  collab.log('edit', '从快照恢复内容（待审查）', buildDocMeta())
  toast.success('已加载快照内容，请在变更审查中确认')
}

async function addComment() {
  if (!props.context.entityId || !newComment.value.trim()) return
  try {
    await collab.addComment(props.context.entityId, newComment.value, buildDocMeta())
    newComment.value = ''
    toast.success('批注已同步')
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '批注添加失败')
  }
}

function formatTime(ts: number) {
  return new Date(ts).toLocaleString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

function formatChars(value?: number) {
  if (!value) return '0 字符'
  if (value >= 10000) return `${(value / 10000).toFixed(1)} 万字符`
  return `${value} 字符`
}

async function loadCurrentCollaboration() {
  if (!enableCollab.value || !props.context.entityId) return
  await Promise.all([
    collab.loadForDoc(props.context.entityId),
    collab.loadRecentActivity(),
  ])
}

async function toggleComment(id: number) {
  try {
    await collab.toggleComment(id)
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '批注状态更新失败')
  }
}

async function removeComment(id: number) {
  try {
    await collab.removeComment(id)
    toast.success('批注已删除')
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '批注删除失败')
  }
}

async function deleteSnapshot(id: number) {
  try {
    await collab.deleteSnapshot(id)
    toast.success('快照已删除')
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '快照删除失败')
  }
}

function selectModel(id: number) {
  ai.selectModel(id)
  showModelMenu.value = false
}

async function handleSaveModel(data: Parameters<typeof ai.addModel>[0]) {
  try {
    await ai.addModel(data)
    toast.success('模型已保存')
  } catch (e) {
    toast.error(e instanceof Error ? e.message : '保存失败')
  }
}

async function handleRemoveModel(id: number) {
  try {
    await ai.removeModel(id)
    toast.success('已删除')
  } catch {
    toast.error('删除失败')
  }
}

function openAddModel() {
  editingModel.value = null
  showModelDialog.value = true
  showModelMenu.value = false
}

function openEditModel(m: SavedModel) {
  editingModel.value = m
  showModelDialog.value = true
  showModelMenu.value = false
}

function closeMenus() {
  showModelMenu.value = false
  showTargetMenu.value = false
  showContextMenu.value = false
}

function onResizeMove(e: MouseEvent) {
  if (!resizing.value) return
  const workspace = document.querySelector('.editor-workspace') as HTMLElement | null
  if (!workspace) return
  const rect = workspace.getBoundingClientRect()
  ai.setSidebarWidth(rect.right - e.clientX)
}

function stopResize() {
  resizing.value = false
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
}

function startResize(e: MouseEvent) {
  e.preventDefault()
  resizing.value = true
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

function onWindowResize() {
  ai.clampSidebarToViewport()
}

watch(() => ai.activeTab, (tab) => {
  if (tab === 'collab') loadCurrentCollaboration()
})

watch(() => props.context.kind, () => {
  if (!enableCollab.value && ai.activeTab === 'collab') {
    ai.activeTab = 'chat'
  }
})

watch(() => props.context.entityId, () => {
  if (ai.activeTab === 'collab') loadCurrentCollaboration()
})

onMounted(() => {
  clockTimer = window.setInterval(() => {
    if (ai.streaming) now.value = Date.now()
  }, 500)
  window.addEventListener('mousemove', onResizeMove)
  window.addEventListener('mouseup', stopResize)
  window.addEventListener('resize', onWindowResize)
  contextDraft.value = String(ai.contextBudget)
  ai.clampSidebarToViewport()
  ai.loadModels()
  ai.loadSkills()
  if (ai.activeTab === 'collab') loadCurrentCollaboration()
})

onUnmounted(() => {
  if (clockTimer !== null) window.clearInterval(clockTimer)
  window.removeEventListener('mousemove', onResizeMove)
  window.removeEventListener('mouseup', stopResize)
  window.removeEventListener('resize', onWindowResize)
})
</script>

<template>
  <aside class="ai-sidebar" :style="sidebarStyle">
    <div class="ai-resize-handle" title="拖动调整宽度" @mousedown="startResize" />

    <header class="ai-sidebar-header">
      <div class="ai-sidebar-title">
        <Bot :size="18" class="text-primary" />
        <span>{{ panelTitle }}</span>
      </div>
      <button type="button" class="ai-icon-btn" title="关闭" @click="emit('close')">
        <ChevronRight :size="18" />
      </button>
    </header>

    <nav class="ai-sidebar-tabs">
      <button type="button" :class="{ active: ai.activeTab === 'chat' }" @click="ai.activeTab = 'chat'">
        <Sparkles :size="14" /> 助手
      </button>
      <button type="button" :class="{ active: ai.activeTab === 'collab' }" @click="ai.activeTab = 'collab'" v-if="enableCollab">
        <Users :size="14" /> 协作
      </button>
      <button type="button" :class="{ active: ai.activeTab === 'settings' }" @click="ai.activeTab = 'settings'">
        <Settings :size="14" /> 设置
      </button>
    </nav>

    <!-- Chat -->
    <div v-show="ai.activeTab === 'chat'" class="ai-panel flex flex-col flex-1 min-h-0">
      <div v-if="!ai.configured" class="ai-banner">
        请点击模型选择器添加模型并配置 API Key
      </div>

      <div class="ai-messages flex-1 min-h-0 overflow-y-auto">
        <div v-if="!ai.messages.length" class="ai-empty">
          <Bot :size="32" class="opacity-30 mb-3" />
          <p class="text-sm font-medium text-text mb-1">{{ panelTitle }}</p>
          <p class="text-xs text-text-muted leading-relaxed px-4">
            已加载 {{ ai.skills.length }} 项项目 Skill{{ context.kind === 'document' ? '，可润色、检查、生成 frontmatter 等' : '，可编辑 Vue/CSS/Markdown 首屏资源' }}
          </p>
        </div>

        <div v-for="msg in ai.messages" :key="msg.id" class="ai-message" :class="msg.role">
          <div class="ai-message-role">{{ msg.role === 'user' ? '你' : '助手' }}</div>
          <div v-if="msg.role === 'assistant'" class="ai-message-meta">
            <span v-if="displayDuration(msg)">{{ displayDuration(msg) }}</span>
            <span v-if="formatUsage(msg)">{{ formatUsage(msg) }}</span>
            <span v-if="msg.usage?.promptTokens">上下文 {{ formatTokenCount(msg.usage.promptTokens) }}</span>
            <span v-else-if="msg.contextTokens">上下文约 {{ formatTokenCount(msg.contextTokens) }}</span>
          </div>
          <div class="ai-message-body" :class="{ 'is-user': msg.role === 'user' }">
            <div v-if="msg.role === 'user'" class="ai-user-content">
              <template
                v-for="(part, partIndex) in userMessageParts(msg.content)"
                :key="partIndex"
              >
                <span v-if="part.type === 'text'">{{ part.text }}</span>
                <button
                  v-else
                  type="button"
                  class="ai-user-file-chip"
                  :title="part.target.filePath || part.target.label"
                  @click="openMentionedTarget(part.target)"
                >
                  {{ part.text }}
                </button>
              </template>
            </div>
            <AiMessageContent
              v-else
              :content="msg.content"
              :reasoning="msg.reasoning"
              :streaming="msg.streaming"
              :image-context="docImageContext"
              @review="applyMarkdownFromMessage(msg, $event)"
              @review-all="applyAllMarkdownFromMessage(msg)"
            />
          </div>
        </div>
        <div ref="chatEndRef" />
      </div>

      <div v-if="ai.messages.some(m => m.role === 'assistant' && m.content)" class="ai-actions-bar">
        <button type="button" class="ai-action-btn" @click="applyLastMarkdown">
          <Check :size="14" /> 审查变更
        </button>
        <button type="button" class="ai-action-btn" @click="copyLastReply">
          <Copy :size="14" /> 复制
        </button>
        <button type="button" class="ai-action-btn" @click="ai.clearChat()">
          <Trash2 :size="14" /> 清空
        </button>
      </div>

      <div class="ai-composer-wrap">
        <div class="ai-quick-prompts ai-quick-prompts--compact">
          <button
            v-for="q in quickPrompts"
            :key="q.id"
            type="button"
            class="ai-chip"
            :disabled="ai.streaming || !canUseAi"
            @click="handleQuickPrompt(q.prompt)"
          >
            {{ q.label }}
          </button>
        </div>

        <div class="ai-composer">
          <div
            ref="composerInputRef"
            class="ai-composer-input"
            role="textbox"
            aria-multiline="true"
            data-placeholder="您正在与 AI 助手聊天"
            :contenteditable="!ai.streaming"
            @input="handleComposerInput"
            @keydown="handleComposerKeydown"
            @paste="handleComposerPaste"
            @click="handleComposerClick"
          ></div>

          <div class="ai-composer-toolbar">
            <div class="ai-composer-tools">
              <button
                type="button"
                class="ai-composer-tool"
                :class="{ active: showTargetMenu || !activeTarget.current }"
                title="指定文件"
                @click="showTargetMenu = !showTargetMenu"
              >
                <AtSign :size="16" />
              </button>
              <div v-if="showTargetMenu" class="ai-target-popover">
                <header class="ai-target-popover-head">指定文件</header>
                <button
                  v-for="target in targetOptions"
                  :key="target.id"
                  type="button"
                  class="ai-target-popover-item"
                  :class="{ active: target.id === activeTarget.id }"
                  @click="selectTarget(target)"
                >
                  <span class="ai-target-name">{{ target.label }}</span>
                  <span class="ai-target-meta">{{ target.fileType || context.kind }}</span>
                </button>
              </div>
              <button type="button" class="ai-composer-tool ai-composer-tool--placeholder" disabled aria-hidden="true">
                <Hash :size="16" />
              </button>
              <button type="button" class="ai-composer-tool ai-composer-tool--placeholder" disabled aria-hidden="true">
                <Image :size="16" />
              </button>
            </div>

            <div class="ai-composer-toolbar-right">
              <div class="ai-context-meter-wrap">
                <button
                  type="button"
                  class="ai-context-meter"
                  :style="contextRingStyle"
                  :title="`上下文 ${formatTokenCount(ai.currentContextTokens)} / ${formatTokenCount(ai.contextBudget)}`"
                  @click="showContextMenu = !showContextMenu; contextDraft = String(ai.contextBudget)"
                >
                  <span>{{ contextPercent }}%</span>
                </button>
                <div v-if="showContextMenu" class="ai-context-popover">
                  <header>
                    <span>上下文预算</span>
                    <button type="button" @click="ai.compactHistory(false)">压缩</button>
                  </header>
                  <p>当前约 {{ formatTokenCount(ai.currentContextTokens) }} / {{ formatTokenCount(ai.contextBudget) }} tokens</p>
                  <div class="ai-context-presets">
                    <button type="button" @click="applyContextBudget(200000)">200K</button>
                    <button type="button" @click="applyContextBudget(1000000)">1M</button>
                  </div>
                  <label>
                    <span>自定义 tokens</span>
                    <input v-model="contextDraft" type="number" min="8000" step="1000" @keydown.enter.prevent="applyContextBudget()" />
                  </label>
                  <button type="button" class="ai-context-apply" @click="applyContextBudget()">应用</button>
                  <p class="ai-context-hint">也可以输入 /compact 手动压缩历史。</p>
                </div>
              </div>
              <div class="ai-model-picker">
                <button
                  type="button"
                  class="ai-model-trigger"
                  :class="{ open: showModelMenu }"
                  @click="showModelMenu = !showModelMenu"
                >
                  <Sparkles :size="13" class="shrink-0 text-primary opacity-80" />
                  <span class="ai-model-trigger-label">{{ ai.activeModel?.label || '选择模型' }}</span>
                  <ChevronUp v-if="showModelMenu" :size="13" class="shrink-0 opacity-50" />
                  <ChevronDown v-else :size="13" class="shrink-0 opacity-50" />
                </button>

                <div v-if="showModelMenu" class="ai-model-popover">
                  <div class="ai-model-popover-scroll">
                    <section v-if="providerModels.length" class="ai-model-section">
                      <header class="ai-model-section-head">
                        <span>服务商模型</span>
                        <Info :size="12" class="opacity-50" />
                      </header>
                      <button
                        v-for="m in providerModels"
                        :key="m.id"
                        type="button"
                        class="ai-model-popover-item"
                        :class="{ active: m.id === ai.activeModelId }"
                        @click="selectModel(m.id)"
                      >
                        <span class="ai-model-icon" :class="`ai-model-icon--${m.providerId}`">{{ providerIcon(m.providerId) }}</span>
                        <span class="ai-model-popover-item-text">
                          <span class="truncate">{{ m.label }}</span>
                          <span class="ai-model-popover-item-sub">{{ providerName(m.providerId) }}</span>
                        </span>
                        <Check v-if="m.id === ai.activeModelId" :size="14" class="text-primary shrink-0" />
                      </button>
                    </section>

                    <section v-if="customModels.length" class="ai-model-section">
                      <header class="ai-model-section-head">
                        <span>自定义模型</span>
                        <Info :size="12" class="opacity-50" />
                      </header>
                      <button
                        v-for="m in customModels"
                        :key="m.id"
                        type="button"
                        class="ai-model-popover-item"
                        :class="{ active: m.id === ai.activeModelId }"
                        @click="selectModel(m.id)"
                      >
                        <span class="ai-model-icon ai-model-icon--custom">{{ providerIcon('custom') }}</span>
                        <span class="ai-model-popover-item-text">
                          <span class="truncate">{{ m.label }}</span>
                          <span class="ai-model-popover-item-sub">{{ m.model }}</span>
                        </span>
                        <Check v-if="m.id === ai.activeModelId" :size="14" class="text-primary shrink-0" />
                      </button>
                    </section>

                    <p v-if="!ai.savedModels.length" class="ai-model-popover-empty">尚未添加模型</p>
                  </div>

                  <button type="button" class="ai-model-popover-add" @click="openAddModel">
                    添加模型
                  </button>
                </div>
              </div>

              <button
                v-if="ai.streaming"
                type="button"
                class="ai-composer-send stop"
                title="停止"
                @click="ai.stopStreaming()"
              >
                <Square :size="15" />
              </button>
              <button
                v-else
                type="button"
                class="ai-composer-send"
                title="发送"
                :disabled="!input.trim()"
                @click="handleSend"
              >
                <ArrowUp :size="17" stroke-width="2.5" />
              </button>
            </div>
          </div>
        </div>

        <div v-if="showModelMenu" class="fixed inset-0 z-10" @click="closeMenus" />
      </div>
    </div>

    <!-- Collaboration -->
    <div v-show="ai.activeTab === 'collab'" class="ai-collab-panel">
      <div class="ai-collab-scroll">
      <section class="ai-collab-section">
        <h3><User :size="14" /> 协作者身份</h3>
        <input
          :value="collab.displayName"
          class="ai-settings-input"
          placeholder="显示名称"
          @change="collab.setDisplayName(($event.target as HTMLInputElement).value)"
        />
        <p class="ai-hint">批注、快照与活动记录同步至服务器；网络异常时显示最近一次本机缓存</p>
        <div v-if="enableCollab" class="ai-collab-status" :class="{ error: collab.collaborationError }">
          <span v-if="collab.collaborationError">同步失败：{{ collab.collaborationError }}</span>
          <span v-else-if="collab.collaborationLoading">正在加载服务器协作记录…</span>
          <span v-else-if="collab.collaborationSyncing">正在同步更改…</span>
          <span v-else>服务器协作记录已就绪</span>
        </div>
      </section>

      <section v-if="enableCollab" class="ai-collab-section">
        <h3><Camera :size="14" /> 版本快照</h3>
        <div class="flex gap-2 mb-2">
          <input v-model="snapshotLabel" class="ai-settings-input flex-1" placeholder="快照备注（可选）" :disabled="collab.collaborationSyncing" />
          <button type="button" class="ai-action-btn primary" :disabled="collab.collaborationSyncing" @click="createSnapshot">保存</button>
        </div>
        <ul v-if="docSnapshots.length" class="ai-snapshot-list">
          <li v-for="s in docSnapshots" :key="s.id">
            <div class="flex-1 min-w-0">
              <p class="text-sm font-medium truncate">{{ s.label }}</p>
              <p class="text-[11px] text-text-muted">
                {{ s.user }} · {{ formatTime(s.at) }} · {{ formatChars(s.contentLength) }}
                <span v-if="s.contentHash" :title="s.contentHash"> · hash {{ s.contentHash.slice(0, 8) }}</span>
              </p>
            </div>
            <button type="button" class="ai-icon-btn" title="恢复" @click="restoreSnapshot(s.content)">
              <RotateCcw :size="14" />
            </button>
            <button type="button" class="ai-icon-btn" title="删除" :disabled="collab.collaborationSyncing" @click="deleteSnapshot(s.id)">
              <X :size="14" />
            </button>
          </li>
        </ul>
        <p v-else-if="collab.collaborationLoading" class="ai-hint">正在加载服务器快照…</p>
        <p v-else class="ai-hint">暂无快照，重大修改前建议保存</p>
      </section>

      <section v-if="enableCollab" class="ai-collab-section">
        <h3><MessageSquare :size="14" /> 文档批注</h3>
        <div class="flex gap-2 mb-2">
          <input
            v-model="newComment"
            class="ai-settings-input flex-1"
            placeholder="添加待办或协作备注…"
            :disabled="collab.collaborationSyncing"
            @keydown.enter="addComment"
          />
          <button type="button" class="ai-action-btn primary" :disabled="collab.collaborationSyncing" @click="addComment">添加</button>
        </div>
        <ul v-if="docComments.length" class="ai-comment-list">
          <li v-for="c in docComments" :key="c.id" :class="{ resolved: c.resolved }">
            <button type="button" class="ai-comment-check" :disabled="collab.collaborationSyncing" @click="toggleComment(c.id)">
              <Check v-if="c.resolved" :size="12" />
            </button>
            <div class="flex-1 min-w-0">
              <p class="text-sm">{{ c.text }}</p>
              <p class="text-[11px] text-text-muted">
                {{ c.user }} · {{ formatTime(c.at) }}
                <span v-if="c.resolved && c.resolvedBy"> · {{ c.resolvedBy }} 已解决</span>
              </p>
            </div>
            <button type="button" class="ai-icon-btn" :disabled="collab.collaborationSyncing" @click="removeComment(c.id)">
              <X :size="12" />
            </button>
          </li>
        </ul>
        <p v-else-if="collab.collaborationLoading" class="ai-hint">正在加载服务器批注…</p>
        <p v-else class="ai-hint">暂无批注，可用来记录待确认事项、审查意见或交接备注</p>
      </section>
      </div>

      <section class="ai-activity-section">
        <button type="button" class="ai-activity-header" @click="showActivityModal = true">
          <h3 class="mb-0!"><Clock :size="14" /> 活动记录</h3>
          <span class="ai-activity-header-action">
            <span v-if="collab.activityTotal" class="ai-activity-count">{{ collab.activityTotal }}</span>
            <ChevronRight :size="14" />
          </span>
        </button>
        <div class="ai-activity-scroll">
          <div v-if="collab.activityLoading" class="ai-hint text-center py-4">加载中…</div>
          <ActivityLogList v-else-if="collab.activity.length" :items="collab.activity" />
          <p v-else class="ai-hint text-center py-4">暂无活动记录</p>
        </div>
        <button type="button" class="ai-activity-more-btn" @click="showActivityModal = true">
          查看详情
        </button>
      </section>

      <ActivityLogModal :open="showActivityModal" @close="showActivityModal = false" />
    </div>

    <!-- Settings -->
    <div v-show="ai.activeTab === 'settings'" class="ai-panel flex flex-col flex-1 min-h-0 overflow-y-auto">
      <section class="ai-collab-section">
        <div class="flex items-center justify-between mb-2">
          <h3 class="mb-0!">已保存模型</h3>
          <button type="button" class="ai-action-btn primary" @click="openAddModel">
            <Plus :size="12" /> 添加
          </button>
        </div>
        <ul v-if="ai.savedModels.length" class="ai-saved-model-list">
          <li v-for="m in ai.savedModels" :key="m.id" :class="{ active: m.id === ai.activeModelId }">
            <button type="button" class="flex-1 min-w-0 text-left" @click="selectModel(m.id)">
              <p class="text-sm font-medium truncate">{{ m.label }}</p>
              <p class="text-[11px] text-text-muted truncate">{{ m.model }}</p>
            </button>
            <button type="button" class="ai-icon-btn" title="编辑" @click="openEditModel(m)">
              <Pencil :size="13" />
            </button>
            <button type="button" class="ai-icon-btn" title="删除" @click="handleRemoveModel(m.id)">
              <Trash2 :size="13" />
            </button>
          </li>
        </ul>
        <p v-else class="ai-hint">尚未添加模型，API Key 加密存储于服务器</p>
      </section>

      <section class="ai-collab-section">
        <h3>已加载 Skills</h3>
        <ul class="ai-skill-list">
          <li v-for="s in ai.skills" :key="s.id">
            <Check :size="12" class="text-primary shrink-0" />
            <span>{{ s.name }}</span>
          </li>
        </ul>
        <p class="ai-hint">由服务端加载 <code class="text-[11px]">resources/ai/skills/</code></p>
      </section>

      <div v-if="ai.configured" class="ai-config-ok">
        <Check :size="14" /> 当前模型已就绪
      </div>
    </div>

    <AiModelDialog
      :open="showModelDialog"
      :edit-model="editingModel"
      @close="showModelDialog = false"
      @save="handleSaveModel"
    />
  </aside>
</template>
