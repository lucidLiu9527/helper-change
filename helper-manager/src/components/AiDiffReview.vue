<script setup lang="ts">
import { computed } from 'vue'
import { Check, X } from 'lucide-vue-next'
import type { DiffLine } from '@/utils/diff'

const props = defineProps<{
  lines: DiffLine[]
  label?: string
  targetLabel?: string
  files?: { targetKey: string; targetLabel: string }[]
  activeTargetKey?: string
  added: number
  removed: number
}>()

const emit = defineEmits<{
  accept: []
  reject: []
  selectFile: [targetKey: string]
}>()

const hasChanges = computed(() => props.added > 0 || props.removed > 0)
</script>

<template>
  <div class="ai-diff-review">
    <header class="ai-diff-review-header">
      <div class="min-w-0">
        <h3 class="ai-diff-review-title">变更审查</h3>
        <p class="ai-diff-review-sub">
          {{ label || 'AI 建议的修改' }}
          <span v-if="hasChanges" class="ai-diff-stats">
            <span class="ai-diff-stat-add">+{{ added }}</span>
            <span class="ai-diff-stat-del">−{{ removed }}</span>
          </span>
          <span v-else class="text-text-muted">（无差异）</span>
        </p>
      </div>
      <div class="ai-diff-review-actions">
        <button type="button" class="ai-diff-btn reject" @click="emit('reject')">
          <X :size="14" /> 拒绝
        </button>
        <button type="button" class="ai-diff-btn accept" :disabled="!hasChanges" @click="emit('accept')">
          <Check :size="14" /> 接受
        </button>
      </div>
    </header>

    <div class="ai-diff-file-list">
      <button
        v-for="file in files?.length ? files : [{ targetKey: activeTargetKey || 'current', targetLabel: targetLabel || '当前文件' }]"
        :key="file.targetKey"
        type="button"
        class="ai-diff-file-item"
        :class="{ active: file.targetKey === activeTargetKey }"
        @click="emit('selectFile', file.targetKey)"
      >
        <span class="ai-diff-file-dot" />
        <span class="ai-diff-file-name">{{ file.targetLabel || '当前文件' }}</span>
        <span v-if="file.targetKey === activeTargetKey && hasChanges" class="ai-diff-file-stats">
          <span class="ai-diff-stat-add">+{{ added }}</span>
          <span class="ai-diff-stat-del">−{{ removed }}</span>
        </span>
      </button>
    </div>

    <div class="ai-diff-review-body">
      <pre class="ai-diff-scroll"><code><div
        v-for="(line, i) in lines"
        :key="i"
        class="ai-diff-line"
        :class="`ai-diff-line--${line.type}`"
      ><span class="ai-diff-gutter">{{ line.type === 'add' ? '+' : line.type === 'remove' ? '−' : ' ' }}</span><span class="ai-diff-num">{{ line.oldLine ?? '' }}</span><span class="ai-diff-num">{{ line.newLine ?? '' }}</span><span class="ai-diff-text">{{ line.content || ' ' }}</span></div></code></pre>
    </div>
  </div>
</template>
