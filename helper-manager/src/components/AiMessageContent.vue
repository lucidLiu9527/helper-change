<script setup lang="ts">
import { computed } from 'vue'
import { buildReplyViewSections } from '@/ai/parseReply'
import { renderMarkdown } from '@/composables/useMarkdownRenderer'
import { stripFrontmatter, type MarkdownImageContext } from '@/utils/markdown'

const props = defineProps<{
  content: string
  reasoning?: string
  streaming?: boolean
  imageContext?: MarkdownImageContext
}>()

const emit = defineEmits<{
  review: [index: number]
  reviewAll: []
}>()

const extractedThinking = computed(() => {
  const blocks = [...props.content.matchAll(/<think>([\s\S]*?)(?:<\/think>|$)/gi)]
  return blocks.map(m => m[1]?.trim()).filter(Boolean).join('\n')
})

const displayContent = computed(() =>
  props.content
    .replace(/<think>[\s\S]*?<\/think>/gi, '')
    .replace(/<think>[\s\S]*$/gi, '')
    .trim(),
)

const reasoningText = computed(() =>
  [props.reasoning, extractedThinking.value].filter(Boolean).join('\n'),
)

const latestThinkingLine = computed(() => {
  const text = reasoningText.value
  if (!text) return ''
  const lines = text.split(/\r?\n/)
  if (!text.endsWith('\n')) lines.pop()
  return [...lines].reverse().find(line => line.trim())?.trim() ?? ''
})

const sections = computed(() => buildReplyViewSections(displayContent.value))
const documentSections = computed(() => sections.value.filter(sec => sec.type === 'document'))
const nonDocumentSections = computed(() => sections.value.filter(sec => sec.type !== 'document'))

function html(md: string, sectionType: string) {
  const source = sectionType === 'document' ? stripFrontmatter(md) : md
  return renderMarkdown(source, props.imageContext)
}
</script>

<template>
  <div v-if="streaming" class="ai-message-streaming">
    <div v-if="latestThinkingLine" class="ai-thinking-line" :title="latestThinkingLine">
      <span class="ai-thinking-dot" />
      <span class="ai-thinking-text">{{ latestThinkingLine }}</span>
    </div>
    <div v-if="displayContent.trim()" class="ai-message-rich ai-message-rich--streaming">
      <section
        v-for="(sec, i) in nonDocumentSections"
        :key="i"
        class="ai-message-section"
        :class="`ai-message-section--${sec.type}`"
      >
        <header v-if="sec.label" class="ai-message-section-label">
          {{ sec.label }}
          <span v-if="sec.mode" class="ai-message-section-badge">{{ sec.mode }}</span>
        </header>
        <div class="md-preview ai-md-preview" v-html="html(sec.markdown, sec.type)" />
      </section>
      <section v-if="documentSections.length" class="ai-message-section ai-message-section--document-batch">
        <header class="ai-message-section-label">
          <span>修改文件</span>
          <span class="ai-message-section-badge">{{ documentSections.length }} files</span>
          <button
            v-if="!streaming && documentSections.length > 1"
            type="button"
            class="ai-document-review-all-btn"
            @click="emit('reviewAll')"
          >
            审查全部
          </button>
        </header>
        <details
          v-for="sec in documentSections"
          :key="sec.index"
          class="ai-document-code"
          open
        >
          <summary>
            <span>{{ sec.file || sec.label || '未命名文件' }}</span>
            <button type="button" class="ai-document-review-btn" @click.stop="emit('review', sec.index ?? 0)">审批</button>
          </summary>
          <pre><code>{{ sec.markdown }}</code></pre>
        </details>
      </section>
      <span class="ai-cursor">▍</span>
    </div>
  </div>
  <div v-else class="ai-message-rich">
    <section
      v-for="(sec, i) in nonDocumentSections"
      :key="i"
      class="ai-message-section"
      :class="`ai-message-section--${sec.type}`"
    >
      <header v-if="sec.label" class="ai-message-section-label">
        {{ sec.label }}
        <span v-if="sec.mode" class="ai-message-section-badge">{{ sec.mode }}</span>
      </header>
      <div class="md-preview ai-md-preview" v-html="html(sec.markdown, sec.type)" />
    </section>
    <section v-if="documentSections.length" class="ai-message-section ai-message-section--document-batch">
      <header class="ai-message-section-label">
        <span>修改文件</span>
        <span class="ai-message-section-badge">{{ documentSections.length }} files</span>
        <button
          v-if="documentSections.length > 1"
          type="button"
          class="ai-document-review-all-btn"
          @click="emit('reviewAll')"
        >
          审查全部
        </button>
      </header>
      <details
        v-for="sec in documentSections"
        :key="sec.index"
        class="ai-document-code"
        open
      >
        <summary>
          <span>{{ sec.file || sec.label || '未命名文件' }}</span>
          <button type="button" class="ai-document-review-btn" @click.stop="emit('review', sec.index ?? 0)">审批</button>
        </summary>
        <pre><code>{{ sec.markdown }}</code></pre>
      </details>
    </section>
  </div>
</template>
