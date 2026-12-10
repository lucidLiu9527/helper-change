<script setup lang="ts">
import { computed, nextTick, useSlots, watch } from 'vue'
import type { AiEditorContext, AiFileTarget } from '@/types/aiEditor'
import type { ParsedDocument } from '@/ai/parseReply'
import AiSidebar from './AiSidebar.vue'
import AiDiffReview from './AiDiffReview.vue'
import { useAiApplyReview } from '@/composables/useAiApplyReview'
import { Columns2 } from 'lucide-vue-next'
import { toast } from 'vue-sonner'

const props = defineProps<{
  context: AiEditorContext
  content: string
  aiOpen: boolean
  transformAccepted?: (value: string) => string
  saveAccepted?: () => Promise<void> | void
  fileTargets?: AiFileTarget[]
}>()

const emit = defineEmits<{
  'update:content': [value: string]
  'update:aiOpen': [value: boolean]
  'open-file-target': [targetId: string]
  unsaved: []
}>()

const slots = useSlots()
const hasPreviewSlot = computed(() => typeof slots.preview === 'function')

const showPreview = defineModel<boolean>('showPreview', { default: true })
const rightPanel = defineModel<'preview' | 'diff'>('rightPanel', { default: 'preview' })

function applyContent(value: string) {
  const next = props.transformAccepted ? props.transformAccepted(value) : value
  emit('update:content', next)
  emit('unsaved')
}

const review = useAiApplyReview(() => props.content, applyContent)

const showRightPanel = computed(() =>
  review.isReviewing.value || (showPreview.value && hasPreviewSlot.value),
)
const currentTargetKey = computed(() => {
  const current = props.fileTargets?.find(target => target.current)
  return current?.id ?? `current:${props.context.kind}:${props.context.entityId ?? props.context.filePath ?? props.context.title ?? 'untitled'}`
})

watch(currentTargetKey, key => {
  review.setActiveTarget(key)
  if (review.isReviewing.value) {
    rightPanel.value = 'diff'
    if (hasPreviewSlot.value) showPreview.value = true
  } else if (rightPanel.value === 'diff' && hasPreviewSlot.value) {
    rightPanel.value = 'preview'
  }
}, { immediate: true })

function onProposeChange(
  payload: ParsedDocument | string,
  targetLabel?: string,
  targetId?: string,
  targetContent?: string,
  options: { silent?: boolean } = {},
) {
  const key = targetId || currentTargetKey.value
  const hadReview = review.isReviewing.value
  const staged = review.proposeChange(payload, 'AI 建议', targetLabel || targetFileLabel.value, key, targetContent)
  if (!staged) {
    if (!options.silent) {
      toast.info('AI 建议与当前文件无差异，已跳过审查')
    }
    return
  }
  if (!hadReview && key !== currentTargetKey.value) {
    emit('open-file-target', key)
  }
  rightPanel.value = 'diff'
  if (hasPreviewSlot.value) showPreview.value = true
}

function selectReviewFile(targetKey: string) {
  if (targetKey !== currentTargetKey.value) {
    emit('open-file-target', targetKey)
  }
}

const targetFileLabel = computed(() =>
  props.context.filePath || props.context.fileName || props.context.title || '当前文件',
)

async function acceptChange() {
  const nextTargetKey = review.acceptChange()
  await nextTick()
  await props.saveAccepted?.()
  if (nextTargetKey) {
    emit('open-file-target', nextTargetKey)
    rightPanel.value = 'diff'
    if (hasPreviewSlot.value) showPreview.value = true
  } else if (hasPreviewSlot.value) {
    rightPanel.value = 'preview'
  }
  toast.success('已接受变更')
}

function rejectChange() {
  const nextTargetKey = review.rejectChange()
  if (nextTargetKey) {
    emit('open-file-target', nextTargetKey)
    rightPanel.value = 'diff'
    if (hasPreviewSlot.value) showPreview.value = true
  } else if (hasPreviewSlot.value) {
    rightPanel.value = 'preview'
  }
  toast.info('已拒绝变更')
}

function closeAi() {
  emit('update:aiOpen', false)
}
</script>

<template>
  <div class="editor-workspace flex-1 min-h-0 min-w-0" :class="{ 'editor-workspace--ai': aiOpen }">
    <div class="editor-split flex-1 flex min-h-0 min-w-0">
      <div class="flex-1 flex flex-col min-w-0 min-h-0">
        <slot name="editor" />
      </div>

      <div v-if="showRightPanel" class="editor-right-panel flex-1 flex flex-col min-w-0 min-h-0 border-l border-border">
        <div v-if="review.isReviewing.value && hasPreviewSlot" class="editor-right-toolbar">
          <button
            type="button"
            class="editor-panel-tab"
            :class="{ active: rightPanel === 'diff' }"
            @click="rightPanel = 'diff'"
          >
            变更审查
          </button>
          <button
            type="button"
            class="editor-panel-tab"
            :class="{ active: rightPanel === 'preview' }"
            @click="rightPanel = 'preview'"
          >
            <Columns2 :size="13" /> 预览
          </button>
        </div>

        <AiDiffReview
          v-if="review.isReviewing.value && (!hasPreviewSlot || rightPanel === 'diff')"
          :lines="review.diffLines.value"
          :label="review.pendingLabel.value"
          :target-label="review.pendingTargetLabel.value"
          :files="review.pendingFiles.value"
          :active-target-key="currentTargetKey"
          :added="review.stats.value.added"
          :removed="review.stats.value.removed"
          @select-file="selectReviewFile"
          @accept="acceptChange"
          @reject="rejectChange"
        />
        <div v-else-if="hasPreviewSlot && showPreview" class="flex-1 min-h-0 overflow-hidden">
          <slot name="preview" />
        </div>
      </div>
    </div>

    <AiSidebar
      v-if="aiOpen"
      :content="content"
      :context="context"
      :file-targets="fileTargets"
      @propose-change="onProposeChange"
      @open-file-target="emit('open-file-target', $event)"
      @close="closeAi"
    />
  </div>
</template>
