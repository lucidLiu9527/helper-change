<script setup lang="ts">
import { ref, watch, nextTick, computed } from 'vue'
import { useDocStore } from '@/stores/document'
import { useAiStore } from '@/stores/ai'
import { useCollaborationStore } from '@/stores/collaboration'
import {
  Save, Eye, PenLine, Loader, Search, X,
  Image, Code, List, Table, Heading, ChevronDown,
  Minus, FileCode, Sigma, Bot, Columns2, Globe
} from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { cleanupAssets } from '@/api/asset'
import { normalizeMarkdownImageRefs } from '@/utils/markdown'
import MilkdownEditor from './MilkdownEditor.vue'
import EditorAiLayout from './EditorAiLayout.vue'
import type { AiEditorContext, AiFileTarget } from '@/types/aiEditor'
import { startPreview } from '@/composables/useSitePreview'

const store = useDocStore()
const aiStore = useAiStore()
const collabStore = useCollaborationStore()
const milkdownRef = ref<InstanceType<typeof MilkdownEditor> | null>(null)
const content = ref('')
const saved = ref(true)
const saving = ref(false)
const showFind = ref(false)
const findText = ref('')
const replaceText = ref('')
const findInputRef = ref<HTMLInputElement>()
const showHeadingMenu = ref(false)
const showInsertMenu = ref(false)
const showCodeLangMenu = ref(false)
const showImageDialog = ref(false)
const showTableGrid = ref(false)
const imageUrl = ref('')
const imageAlt = ref('')
const tableRows = ref(3)
const tableCols = ref(3)
const activeSide = ref<'left' | 'right'>('right')

watch(() => store.currentDoc, (doc) => {
  if (doc) { content.value = doc.content || ''; saved.value = true }
}, { immediate: true })

watch(content, () => {
  const changed = content.value !== (store.currentDoc?.content || '')
  saved.value = !changed
  store.unsaved = changed
})

function handleEditorKeydown(e: KeyboardEvent) {
  activeSide.value = 'left'
  if ((e.ctrlKey || e.metaKey) && e.key === 's') { e.preventDefault(); doSave() }
  if ((e.ctrlKey || e.metaKey) && e.key === 'f') { e.preventDefault(); showFind.value = true; setTimeout(() => findInputRef.value?.focus(), 50) }
}

function onMilkdownFocus() { activeSide.value = 'right' }

async function doSave() {
  if (!store.currentDoc) return
  saving.value = true
  try {
    const oldContent = store.currentDoc.content || ''
    if (milkdownRef.value?.hasPendingUploads()) {
      const newContent = await milkdownRef.value.flushPendingUploads()
      content.value = newContent
      store.pendingImageCount = 0
      await nextTick()
    }
    cleanupOrphanedImages(oldContent, content.value)
    store.currentDoc.content = content.value
    const result = await store.saveDocument(true)
    if (result?.code === 200) { saved.value = true; store.unsaved = false; toast.success('草稿已保存')
      collabStore.log('save', `保存草稿「${store.currentDoc.title}」`, { id: store.currentDoc.id, title: store.currentDoc.title })
    } else { toast.error('保存失败') }
  } catch {
    toast.error('保存失败')
  }
  saving.value = false
}

async function doPublish() {
  if (!store.currentDoc) return
  saving.value = true
  try {
    const oldContent = store.currentDoc.content || ''
    if (milkdownRef.value?.hasPendingUploads()) {
      const newContent = await milkdownRef.value.flushPendingUploads()
      content.value = newContent
      store.pendingImageCount = 0
      await nextTick()
    }
    cleanupOrphanedImages(oldContent, content.value)
    store.currentDoc.content = content.value
    const result = await store.publishDocument()
    if (result?.code === 200) { saved.value = true; store.unsaved = false; toast.success('文档已发布')
      collabStore.log('publish', `发布「${store.currentDoc.title}」`, { id: store.currentDoc.id, title: store.currentDoc.title })
    } else { toast.error('发布失败') }
  } catch {
    toast.error('发布失败')
  }
  saving.value = false
}

async function openCurrentDocSitePreview() {
  // 预览前先落库，避免未保存的编辑在预览中不可见
  if (!saved.value) await doSave()
  // 预览始终打开站点首页，由用户在站点内继续导航
  await startPreview('/')
}

function extractImageUrls(md: string): string[] {
  const urls: string[] = []
  const regex = /!\[[^\]]*\]\(([^)]+)\)/g
  let match
  while ((match = regex.exec(md)) !== null) {
    if (match[1]!.startsWith('/image/')) urls.push(match[1]!)
  }
  return urls
}

async function cleanupOrphanedImages(oldContent: string, newContent: string) {
  if (!store.currentDoc) return
  const oldUrls = extractImageUrls(oldContent)
  const newUrls = extractImageUrls(newContent)
  const removedUrls = oldUrls.filter(u => !newUrls.includes(u))
  if (removedUrls.length === 0) return
  try {
    await cleanupAssets(store.currentDoc.id, newUrls)
  } catch {}
}

// --- Find & Replace ---
function findNext() {
  if (!findText.value) return
  const el = document.activeElement as HTMLTextAreaElement
  if (!el?.classList.contains('editor-textarea')) return
  const idx = content.value.indexOf(findText.value, el.selectionEnd)
  if (idx >= 0) { el.focus(); el.setSelectionRange(idx, idx + findText.value.length) }
  else { toast.info('没有更多匹配项') }
}

function replaceOne() {
  if (!findText.value) return
  const el = document.activeElement as HTMLTextAreaElement
  if (!el?.classList.contains('editor-textarea')) return
  const selected = content.value.substring(el.selectionStart, el.selectionEnd)
  if (selected === findText.value) {
    content.value = content.value.substring(0, el.selectionStart) + replaceText.value + content.value.substring(el.selectionEnd)
    const np = el.selectionStart + replaceText.value.length
    nextTick(() => { el.focus(); el.setSelectionRange(np, np) })
  }
  findNext()
}

function replaceAll() {
  if (!findText.value) return
  const escaped = findText.value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  const count = (content.value.match(new RegExp(escaped, 'g')) || []).length
  content.value = content.value.split(findText.value).join(replaceText.value)
  toast.success(`已替换 ${count} 处`)
}

// --- Toolbar (operates on Milkdown right panel) ---
function toggleBold() { milkdownRef.value?.toggleMark('strong') }
function toggleItalic() { milkdownRef.value?.toggleMark('emphasis') }
function toggleCode() { milkdownRef.value?.toggleMark('inlineCode') }
function insertAtCursor(before: string, after = '') {
  milkdownRef.value?.wrapSelection(before, after)
}

function setHeading(level: number | null) {
  showHeadingMenu.value = false
  milkdownRef.value?.setHeadingAtCursor(level)
}

function insertImage() {
  showInsertMenu.value = false
  imageUrl.value = ''
  imageAlt.value = ''
  showImageDialog.value = true
  nextTick(() => {
    document.querySelector<HTMLInputElement>('.image-url-input')?.focus()
  })
}
function confirmImage() {
  showImageDialog.value = false
  if (!imageUrl.value) return
  milkdownRef.value?.insertImage(imageUrl.value, imageAlt.value || undefined)
}
function insertHr() { milkdownRef.value?.insertHr() }
function openTableGrid() {
  showInsertMenu.value = false
  tableRows.value = 0
  tableCols.value = 0
  showTableGrid.value = true
}
function confirmTable() {
  showTableGrid.value = false
  if (tableRows.value < 1 || tableCols.value < 1) return
  milkdownRef.value?.insertTable(tableRows.value, tableCols.value)
}
function insertCodeBlock(lang?: string) { milkdownRef.value?.insertCodeBlock(lang) }
function insertFormula() { milkdownRef.value?.insertFormula() }

const codeLanguages = [
  { label: '纯文本', value: '' },
  { label: 'JavaScript', value: 'javascript' },
  { label: 'TypeScript', value: 'typescript' },
  { label: 'Python', value: 'python' },
  { label: 'Java', value: 'java' },
  { label: 'C/C++', value: 'cpp' },
  { label: 'Go', value: 'go' },
  { label: 'Rust', value: 'rust' },
  { label: 'SQL', value: 'sql' },
  { label: 'HTML', value: 'html' },
  { label: 'CSS', value: 'css' },
  { label: 'Shell', value: 'bash' },
  { label: 'JSON', value: 'json' },
  { label: 'YAML', value: 'yaml' },
  { label: 'XML', value: 'xml' },
  { label: 'Markdown', value: 'markdown' },
]

function selectCodeLang(lang: string) {
  showCodeLangMenu.value = false
  showInsertMenu.value = false
  insertCodeBlock(lang || undefined)
}

async function openAiFileTarget(targetId: string) {
  const id = Number(targetId.replace('document:', ''))
  const categoryCode = store.currentCat?.code
  if (!categoryCode) return
  const doc = store.getDocuments(categoryCode).find(item => item.id === id)
  if (doc) {
    await store.fetchDocument(categoryCode, doc.slug)
  }
}

const showPreview = ref(true)

const aiContext = computed<AiEditorContext>(() => {
  const doc = store.currentDoc
  let fm = ''
  if (doc?.frontmatter && typeof doc.frontmatter === 'object') {
    fm = JSON.stringify(doc.frontmatter, null, 2)
  }
  return {
    kind: 'document',
    title: doc?.title,
    slug: doc?.slug,
    categoryName: store.currentCat?.name,
    categoryCode: store.currentCat?.code,
    status: doc?.status,
    frontmatter: fm,
    entityId: doc?.id,
  }
})

const aiFileTargets = computed<AiFileTarget[]>(() => {
  const categoryCode = store.currentCat?.code
  if (!categoryCode) return []
  return store.getDocuments(categoryCode).map(doc => ({
    id: `document:${doc.id}`,
    label: doc.title,
    title: doc.title,
    fileName: `${doc.slug}.md`,
    filePath: `${categoryCode}/${doc.slug}.md`,
    fileType: 'MD',
    content: doc.id === store.currentDoc?.id ? content.value : doc.content,
    current: doc.id === store.currentDoc?.id,
  }))
})

function transformAcceptedContent(value: string) {
  const imageCtx = store.currentCat?.code && store.currentDoc
    ? { categoryCode: store.currentCat.code, docId: store.currentDoc.id }
    : undefined
  return normalizeMarkdownImageRefs(value, imageCtx)
}
</script>

<template>
  <div class="flex-1 flex flex-col min-h-0" v-if="store.currentDoc">
    <!-- Toolbar -->
    <div class="editor-toolbar">
      <div class="flex items-center gap-1">
        <div class="relative">
          <button @mousedown.prevent="showHeadingMenu = !showHeadingMenu; showInsertMenu = false"
            class="editor-toolbar-btn">
            <Heading :size="16" /><ChevronDown :size="12" />
          </button>
          <div v-if="showHeadingMenu" class="absolute top-full left-0 mt-1 bg-surface border border-border rounded-lg shadow-lg py-1 z-30 min-w-[140px]" @click.stop>
            <button v-for="l in 6" :key="l" @mousedown.prevent="setHeading(l)" class="w-full flex items-center gap-2 px-3 py-1.5 text-sm hover:bg-primary-bg cursor-pointer text-left">
              <span class="text-text-muted w-6 text-xs">H{{ l }}</span> {{ '标题 ' + l }}
            </button>
            <div class="border-t border-border my-1" />
            <button @mousedown.prevent="setHeading(null)" class="w-full flex items-center gap-2 px-3 py-1.5 text-sm hover:bg-primary-bg cursor-pointer text-left">
              <span class="text-text-muted w-6 text-xs">¶</span> 正文
            </button>
          </div>
          <div v-if="showHeadingMenu" class="fixed inset-0 z-20" @click="showHeadingMenu = false" />
        </div>

        <button @mousedown.prevent="toggleBold" class="editor-toolbar-btn font-bold" title="加粗">B</button>
        <button @mousedown.prevent="toggleItalic" class="editor-toolbar-btn italic" title="斜体">I</button>
        <button @mousedown.prevent="toggleCode" class="editor-toolbar-btn" title="代码"><Code :size="16" /></button>
        <button @mousedown.prevent="insertAtCursor('- ')" class="editor-toolbar-btn" title="无序列表"><List :size="16" /></button>

        <span class="w-px h-5 bg-border mx-1" />

        <div class="relative">
          <button @mousedown.prevent="showInsertMenu = !showInsertMenu; showHeadingMenu = false"
            class="editor-toolbar-btn">
            插入 <ChevronDown :size="12" />
          </button>
          <div v-if="showInsertMenu" class="absolute top-full left-0 mt-1 bg-surface border border-border rounded-lg shadow-lg py-1 z-30 min-w-[160px]" @click.stop>
            <button @mousedown.prevent="insertImage()" class="w-full flex items-center gap-2 px-3 py-2 text-sm hover:bg-primary-bg cursor-pointer"><Image :size="16" /> 图像</button>
            <button @mousedown.prevent="insertHr(); showInsertMenu = false" class="w-full flex items-center gap-2 px-3 py-2 text-sm hover:bg-primary-bg cursor-pointer"><Minus :size="16" /> 水平分割线</button>
            <button @mousedown.prevent="openTableGrid()" class="w-full flex items-center gap-2 px-3 py-2 text-sm hover:bg-primary-bg cursor-pointer"><Table :size="16" /> 表格</button>
            <div class="relative">
              <button @mousedown.prevent="showCodeLangMenu = !showCodeLangMenu" class="w-full flex items-center gap-2 px-3 py-2 text-sm hover:bg-primary-bg cursor-pointer"><FileCode :size="16" /> 代码块</button>
              <div v-if="showCodeLangMenu" class="absolute left-full top-0 bg-surface border border-border rounded-lg shadow-lg py-1 z-40 min-w-[150px] max-h-[280px] overflow-y-auto" @mousedown.prevent.stop>
                <button v-for="lang in codeLanguages" :key="lang.value" @mousedown.prevent="selectCodeLang(lang.value)" class="w-full flex items-center px-3 py-1.5 text-sm hover:bg-primary-bg cursor-pointer text-left">{{ lang.label }}</button>
              </div>
            </div>
            <button @mousedown.prevent="insertFormula(); showInsertMenu = false" class="w-full flex items-center gap-2 px-3 py-2 text-sm hover:bg-primary-bg cursor-pointer"><Sigma :size="16" /> 公式块</button>
          </div>
          <div v-if="showInsertMenu" class="fixed inset-0 z-20" @click="showInsertMenu = false; showCodeLangMenu = false" />
        </div>
      </div>

      <div class="flex items-center gap-2">
        <span class="tag tag-secondary">{{ store.currentCat?.name }}</span>
        <span class="tag" :class="store.currentDoc.status === 'PUBLISHED' ? 'tag-primary' : 'tag-muted'">
          {{ store.currentDoc.status === 'PUBLISHED' ? '已发布' : '草稿' }}
        </span>
        <span v-if="!saved" class="text-xs text-text-muted">未保存</span>
        <button @click="aiStore.setSidebarOpen(!aiStore.sidebarOpen)" class="editor-toolbar-btn" :class="{ active: aiStore.sidebarOpen }" title="AI 助手">
          <Bot :size="16" />
        </button>
        <button type="button" @click="openCurrentDocSitePreview" class="editor-toolbar-btn" title="站点预览（真实文档页）" aria-label="在新页面预览文档站">
          <Globe :size="16" />
        </button>
        <button @click="showPreview = !showPreview" class="editor-toolbar-btn" :class="{ active: showPreview }" title="切换预览">
          <Columns2 :size="16" />
        </button>
        <button @click="showFind = !showFind" class="editor-toolbar-btn" :class="{ active: showFind }" title="查找替换">
          <Search :size="16" />
        </button>
        <button @click="doSave" :disabled="saved || saving"
          class="btn-ghost" :class="{ active: !saved && !saving }">
          <Loader :size="16" class="animate-spin" v-if="saving" /><Save :size="16" v-else />
          {{ saving ? '保存中' : '存草稿' }}
        </button>
        <button @click="doPublish" :disabled="saving" class="btn-secondary">
          <Eye :size="16" /> 发布
        </button>
      </div>
    </div>

    <!-- Image URL Dialog -->
    <div v-if="showImageDialog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/30" @mousedown.prevent>
      <div class="bg-surface border border-border rounded-xl shadow-xl p-5 w-[360px]" @click.stop>
        <h3 class="text-sm font-medium mb-3">插入图像</h3>
        <input v-model="imageUrl" placeholder="图片 URL（如 https://example.com/img.png）"
          class="image-url-input w-full text-sm bg-transparent border border-border rounded-lg px-3 py-2 mb-3 outline-none focus:border-primary" />
        <input v-model="imageAlt" placeholder="描述文字（可选）"
          class="w-full text-sm bg-transparent border border-border rounded-lg px-3 py-2 mb-4 outline-none focus:border-primary" />
        <div class="flex justify-end gap-2">
          <button @mousedown.prevent="showImageDialog = false" class="px-4 py-1.5 text-sm rounded-lg hover:bg-surface-alt cursor-pointer">取消</button>
          <button @mousedown.prevent="confirmImage" class="px-4 py-1.5 text-sm rounded-lg bg-primary text-white cursor-pointer hover:opacity-90">确定</button>
        </div>
      </div>
    </div>

    <!-- Table Grid Picker -->
    <div v-if="showTableGrid" class="fixed inset-0 z-50 flex items-center justify-center bg-black/30" @mousedown.prevent="showTableGrid = false">
      <div class="bg-surface border border-border rounded-xl shadow-xl p-5" @click.stop @mousedown.prevent>
        <h3 class="text-sm font-medium mb-3">选择表格大小</h3>
        <div style="display: grid; grid-template-columns: repeat(6, 28px); gap: 4px;" class="mb-2">
          <template v-for="r in 5" :key="r">
            <div v-for="c in 6" :key="`${r}-${c}`"
              @mouseenter="tableRows = r; tableCols = c"
              @mousedown.prevent="confirmTable()"
              class="w-7 h-7 rounded cursor-pointer transition-colors"
              :class="r <= tableRows && c <= tableCols ? 'bg-primary-bg border border-primary' : 'border border-border hover:bg-surface-alt'"
            />
          </template>
        </div>
        <div class="text-xs text-center text-text-muted">{{ tableRows }} × {{ tableCols }}</div>
      </div>
    </div>

    <!-- Find & Replace -->
    <div v-if="showFind" class="flex items-center gap-2 px-4 py-2 bg-surface-alt border-b border-border">
      <div class="flex items-center gap-1 flex-1">
        <Search :size="14" class="text-text-muted shrink-0" />
        <input v-model="findText" ref="findInputRef" placeholder="查找..." class="flex-1 bg-transparent text-sm outline-none" @keydown.enter="findNext" />
      </div>
      <div class="flex items-center gap-1">
        <input v-model="replaceText" placeholder="替换为..." class="w-32 bg-transparent text-sm outline-none border-l border-border pl-2" @keydown.enter="replaceOne" />
        <button @click="replaceOne" class="px-2 py-0.5 text-xs rounded hover:bg-primary-bg text-text-muted cursor-pointer">替换</button>
        <button @click="replaceAll" class="px-2 py-0.5 text-xs rounded hover:bg-primary-bg text-text-muted cursor-pointer">全部替换</button>
      </div>
      <button @click="showFind = false" class="p-1 text-text-muted hover:text-text cursor-pointer"><X :size="16" /></button>
    </div>

    <!-- Split editor -->
    <div class="flex-1 flex min-h-0 relative">
      <div v-if="store.loading" class="editor-loading-overlay">
        <Loader :size="20" class="animate-spin text-primary" />
        <span class="text-sm text-text-muted">加载文档…</span>
      </div>
      <EditorAiLayout
        v-model:content="content"
        v-model:ai-open="aiStore.sidebarOpen"
        v-model:show-preview="showPreview"
        :context="aiContext"
        :file-targets="aiFileTargets"
        :transform-accepted="transformAcceptedContent"
        :save-accepted="doSave"
        @open-file-target="openAiFileTarget"
        @unsaved="store.unsaved = true"
        class="flex-1 min-h-0"
      >
        <template #editor>
          <textarea v-model="content" @keydown="handleEditorKeydown"
            class="editor-textarea flex-1 w-full resize-none p-4 text-sm font-mono leading-relaxed bg-surface focus:outline-none"
            placeholder="开始编写 Markdown..." spellcheck="false" />
        </template>
        <template #preview>
          <MilkdownEditor ref="milkdownRef" :content="content" :document-id="store.currentDoc.id" :category-code="store.currentCat?.code" @update:content="content = $event" @focus="onMilkdownFocus" @pending-image-change="store.pendingImageCount = $event" />
        </template>
      </EditorAiLayout>
    </div>
  </div>

  <div class="flex-1 flex items-center justify-center text-text-muted" v-else>
    <div class="text-center">
      <svg class="w-16 h-16 mx-auto mb-4 opacity-30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
        <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/>
        <line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/>
      </svg>
      <p class="text-lg font-medium mb-1">选择一篇文档开始编辑</p>
      <p class="text-sm">从左侧目录中选择分类和文档</p>
    </div>
  </div>
</template>
