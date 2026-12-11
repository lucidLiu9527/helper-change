<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { useHomepageStore } from '@/stores/homepage'
import { useAiStore } from '@/stores/ai'
import { Save, Loader, Bot, Eye } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import EditorAiLayout from './EditorAiLayout.vue'
import type { AiEditorContext, AiFileTarget } from '@/types/aiEditor'
import { startPreview } from '@/composables/useSitePreview'

const store = useHomepageStore()
const aiStore = useAiStore()
const content = ref('')
const saved = ref(true)
const saving = ref(false)
/** AI 变更审查时才打开右侧栏；站点预览直接打开 VitePress 新标签 */
const showPreview = ref(false)

watch(() => store.currentFile, (file) => {
  if (file) { content.value = file.content || ''; saved.value = true }
}, { immediate: true })

watch(content, () => {
  const changed = content.value !== (store.currentFile?.content || '')
  saved.value = !changed
  store.unsaved = changed
})

const aiContext = computed<AiEditorContext>(() => {
  const file = store.currentFile
  return {
    kind: 'homepage-file',
    title: file?.fileName,
    fileName: file?.fileName,
    filePath: file?.filePath,
    fileType: file?.fileType,
    entityId: file?.id,
  }
})

const aiFileTargets = computed<AiFileTarget[]>(() =>
  store.files.map(file => ({
    id: `homepage-file:${file.id}`,
    label: file.filePath || file.fileName,
    title: file.fileName,
    fileName: file.fileName,
    filePath: file.filePath,
    fileType: file.fileType,
    content: file.id === store.currentFile?.id ? content.value : file.content,
    current: file.id === store.currentFile?.id,
  })),
)

async function handlePreview() {
  // 预览前先落库，避免未保存的编辑在预览中不可见
  if (!saved.value) await doSave()
  await startPreview('/')
}

function handleKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key === 's') {
    e.preventDefault()
    doSave()
  }
  if (e.key === 'Tab') {
    e.preventDefault()
    const el = e.target as HTMLTextAreaElement
    const start = el.selectionStart
    const end = el.selectionEnd
    content.value = content.value.substring(0, start) + '  ' + content.value.substring(end)
    setTimeout(() => { el.selectionStart = el.selectionEnd = start + 2 }, 0)
  }
}

function openAiFileTarget(targetId: string) {
  const id = Number(targetId.replace('homepage-file:', ''))
  const file = store.files.find(item => item.id === id)
  if (file) store.currentFile = file
}

async function doSave() {
  if (!store.currentFile) return
  saving.value = true
  try {
    const result = await store.updateFile(store.currentFile.id, { content: content.value })
    if (result?.code === 200) {
      saved.value = true
      store.unsaved = false
      toast.success('文件已保存')
    }
    else { toast.error('保存失败') }
  } catch {
    toast.error('保存失败')
  }
  saving.value = false
}

function getTypeLabel(type: string) {
  switch (type) {
    case 'VUE': return 'Vue 组件'
    case 'CSS': return '样式表'
    case 'MD': return 'Markdown'
    default: return type
  }
}
</script>

<template>
  <div class="flex-1 flex flex-col min-h-0" v-if="store.currentFile">
    <div class="flex items-center justify-between px-4 py-2 border-b border-border bg-surface">
      <div class="flex items-center gap-2">
        <span class="text-xs text-text-muted bg-primary-bg px-2 py-0.5 rounded">{{ getTypeLabel(store.currentFile.fileType) }}</span>
        <span class="text-sm font-medium text-text">{{ store.currentFile.fileName }}</span>
        <span v-if="store.currentFile.description" class="text-xs text-text-muted">- {{ store.currentFile.description }}</span>
      </div>
      <div class="flex items-center gap-2">
        <span v-if="!saved" class="text-xs text-cta font-medium">未保存</span>
        <button type="button" @click="aiStore.setSidebarOpen(!aiStore.sidebarOpen)" class="editor-toolbar-btn" :class="{ active: aiStore.sidebarOpen }" title="AI 助手" aria-label="打开 AI 助手">
          <Bot :size="16" />
        </button>
        <button type="button" @click="handlePreview" class="editor-toolbar-btn" title="打开站点预览" aria-label="在新页面预览站点">
          <Eye :size="16" />
        </button>
        <button type="button" @click="doSave" :disabled="saved || saving"
          class="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md cursor-pointer transition-all font-medium"
          :class="saved ? 'text-text-muted bg-surface-alt' : 'text-white bg-primary hover:bg-primary-dark'">
          <Loader :size="16" class="animate-spin" v-if="saving" />
          <Save :size="16" v-else />
          {{ saving ? '保存中' : '保存' }}
        </button>
      </div>
    </div>

    <EditorAiLayout
      v-model:content="content"
      v-model:ai-open="aiStore.sidebarOpen"
      v-model:show-preview="showPreview"
      :context="aiContext"
      :file-targets="aiFileTargets"
      :save-accepted="doSave"
      class="flex-1 min-h-0"
      @open-file-target="openAiFileTarget"
      @unsaved="store.unsaved = true"
    >
      <template #editor>
        <textarea v-model="content" @keydown="handleKeydown"
          class="w-full h-full resize-none p-4 text-sm font-mono leading-relaxed bg-surface focus:outline-none"
          :placeholder="'在此编辑 ' + store.currentFile.fileName + ' 的内容...'" spellcheck="false" />
      </template>
    </EditorAiLayout>
  </div>

  <div class="flex-1 flex items-center justify-center text-text-muted" v-else>
    <div class="text-center">
      <svg class="w-16 h-16 mx-auto mb-4 opacity-30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
        <polyline points="14 2 14 8 20 8"/>
        <polyline points="16 13 12 17 8 13"/>
      </svg>
      <p class="text-lg font-medium mb-1">选择一个模板文件开始编辑</p>
      <p class="text-sm">从左侧首屏管理中选择模板文件</p>
    </div>
  </div>
</template>
