<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { useHomepageStore } from '@/stores/homepage'
import { useAiStore } from '@/stores/ai'
import { Save, Loader, Bot, Columns2, Eye } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import MilkdownEditor from './MilkdownEditor.vue'
import EditorAiLayout from './EditorAiLayout.vue'
import type { AiEditorContext, AiFileTarget } from '@/types/aiEditor'
import { startPreview } from '@/composables/useSitePreview'

const store = useHomepageStore()
const aiStore = useAiStore()
const milkdownRef = ref<InstanceType<typeof MilkdownEditor> | null>(null)
const content = ref('')
const saved = ref(true)
const saving = ref(false)
const showPreview = ref(true)

watch(() => store.currentDoc, (doc) => {
  if (doc) { content.value = doc.content || ''; saved.value = true }
}, { immediate: true })

watch(content, () => {
  const changed = content.value !== (store.currentDoc?.content || '')
  saved.value = !changed
  store.unsaved = changed
})

const aiContext = computed<AiEditorContext>(() => {
  const doc = store.currentDoc
  return {
    kind: 'homepage-doc',
    title: doc?.title,
    fileName: doc?.filePath?.split('/').pop(),
    filePath: doc?.filePath,
    fileType: 'MD',
    entityId: doc?.id,
  }
})

const aiFileTargets = computed<AiFileTarget[]>(() =>
  store.documents.map(doc => ({
    id: `homepage-doc:${doc.id}`,
    label: doc.filePath || doc.title,
    title: doc.title,
    fileName: doc.filePath?.split('/').pop(),
    filePath: doc.filePath,
    fileType: 'MD',
    content: doc.id === store.currentDoc?.id ? content.value : doc.content,
    current: doc.id === store.currentDoc?.id,
  })),
)

function handleKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key === 's') { e.preventDefault(); doSave() }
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
  const id = Number(targetId.replace('homepage-doc:', ''))
  const doc = store.documents.find(item => item.id === id)
  if (doc) store.currentDoc = doc
}

function onMilkdownFocus() {}

async function openCurrentHomepageDocPreview() {
  // 预览前先落库，避免未保存的编辑在预览中不可见
  if (!saved.value) await doSave()
  // 预览始终打开站点首页，由用户在站点内继续导航
  await startPreview('/')
}

async function doSave() {
  if (!store.currentDoc) return
  saving.value = true
  try {
    const result = await store.updateDocument(store.currentDoc.id, { content: content.value })
    if (result?.code === 200) {
      saved.value = true
      store.unsaved = false
      toast.success('文档已保存')
    }
    else { toast.error('保存失败') }
  } catch {
    toast.error('保存失败')
  }
  saving.value = false
}
</script>

<template>
  <div class="flex-1 flex flex-col min-h-0" v-if="store.currentDoc">
    <div class="flex items-center justify-between px-4 py-2 border-b border-border bg-surface">
      <div class="flex items-center gap-2">
        <span class="text-xs text-text-muted bg-primary-bg px-2 py-0.5 rounded">首屏文档</span>
        <span class="text-sm font-medium text-text">{{ store.currentDoc.title }}</span>
        <span class="text-xs text-text-muted">{{ store.currentDoc.filePath }}</span>
      </div>
      <div class="flex items-center gap-2">
        <span v-if="!saved" class="text-xs text-cta font-medium">未保存</span>
        <button @click="aiStore.setSidebarOpen(!aiStore.sidebarOpen)" class="editor-toolbar-btn" :class="{ active: aiStore.sidebarOpen }" title="AI 助手">
          <Bot :size="16" />
        </button>
        <button type="button" @click="openCurrentHomepageDocPreview" class="editor-toolbar-btn" title="站点预览（真实页面）" aria-label="在新页面预览站点">
          <Eye :size="16" />
        </button>
        <button @click="showPreview = !showPreview" class="editor-toolbar-btn" :class="{ active: showPreview }" title="切换编辑预览">
          <Columns2 :size="16" />
        </button>
        <button @click="doSave" :disabled="saved || saving"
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
          class="editor-textarea flex-1 w-full resize-none p-4 text-sm font-mono leading-relaxed bg-surface focus:outline-none"
          :placeholder="'在此编辑 ' + store.currentDoc.filePath + ' 的完整内容（含 frontmatter）...'" spellcheck="false" />
      </template>
      <template #preview>
        <MilkdownEditor ref="milkdownRef" :content="content" :document-id="0" category-code="" @update:content="content = $event" @focus="onMilkdownFocus" />
      </template>
    </EditorAiLayout>
  </div>

  <div class="flex-1 flex items-center justify-center text-text-muted" v-else>
    <div class="text-center">
      <svg class="w-16 h-16 mx-auto mb-4 opacity-30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/>
        <polyline points="14 2 14 8 20 8"/>
        <line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/>
      </svg>
      <p class="text-lg font-medium mb-1">选择一个首屏文档开始编辑</p>
      <p class="text-sm">从左侧首屏管理中选择文档</p>
    </div>
  </div>
</template>
