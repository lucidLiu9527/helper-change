import { ref, computed } from 'vue'
import { mergeDocumentIntoEditor, type ParsedDocument } from '@/ai/parseReply'
import { computeLineDiff, diffStats, type DiffLine } from '@/utils/diff'

interface PendingReview {
  targetKey: string
  base: string
  next: string
  label: string
  targetLabel: string
}

export function useAiApplyReview(getContent: () => string, setContent: (v: string) => void) {
  const pendingByTarget = ref<Record<string, PendingReview>>({})
  const activeTargetKey = ref('current')

  const currentPending = computed(() => pendingByTarget.value[activeTargetKey.value] ?? null)
  const isReviewing = computed(() => currentPending.value !== null)
  const pendingLabel = computed(() => currentPending.value?.label ?? '')
  const pendingTargetLabel = computed(() => currentPending.value?.targetLabel ?? '')
  const pendingFiles = computed(() => Object.values(pendingByTarget.value))

  const diffLines = computed<DiffLine[]>(() => {
    if (!currentPending.value) return []
    const base = currentPending.value.targetKey === activeTargetKey.value
      ? getContent()
      : currentPending.value.base
    return computeLineDiff(base, currentPending.value.next)
  })

  const stats = computed(() => diffStats(diffLines.value))

  function resolveNewContent(payload: ParsedDocument | string, baseContent = getContent()): string {
    if (typeof payload === 'string') return payload
    return mergeDocumentIntoEditor(baseContent, payload)
  }

  function normalizeForCompare(value: string) {
    return value.replace(/\r\n/g, '\n').trimEnd()
  }

  function setActiveTarget(key: string) {
    activeTargetKey.value = key || 'current'
  }

  function proposeChange(
    payload: ParsedDocument | string,
    label = 'AI 建议',
    targetLabel = '当前文件',
    targetKey = activeTargetKey.value,
    baseContent = getContent(),
  ): boolean {
    const key = targetKey || 'current'
    const nextContent = resolveNewContent(payload, baseContent)
    if (normalizeForCompare(baseContent) === normalizeForCompare(nextContent)) {
      const next = { ...pendingByTarget.value }
      delete next[key]
      pendingByTarget.value = next
      return false
    }
    pendingByTarget.value = {
      ...pendingByTarget.value,
      [key]: {
        targetKey: key,
        base: baseContent,
        next: nextContent,
        label,
        targetLabel,
      },
    }
    return true
  }

  function getNextTargetKey(removingKey: string) {
    const keys = Object.keys(pendingByTarget.value)
    const index = keys.indexOf(removingKey)
    return keys.find(key => key !== removingKey && keys.indexOf(key) > index)
      ?? keys.find(key => key !== removingKey)
      ?? null
  }

  function acceptChange() {
    if (!currentPending.value) return null
    setContent(currentPending.value.next)
    return rejectChange()
  }

  function rejectChange() {
    const removedKey = activeTargetKey.value
    const nextTargetKey = getNextTargetKey(removedKey)
    const next = { ...pendingByTarget.value }
    delete next[removedKey]
    pendingByTarget.value = next
    if (nextTargetKey) {
      activeTargetKey.value = nextTargetKey
    }
    return nextTargetKey
  }

  return {
    isReviewing,
    pendingLabel,
    pendingTargetLabel,
    pendingFiles,
    diffLines,
    stats,
    setActiveTarget,
    proposeChange,
    acceptChange,
    rejectChange,
  }
}
