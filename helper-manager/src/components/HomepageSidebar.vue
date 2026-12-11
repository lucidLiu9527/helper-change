<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { useHomepageStore } from '@/stores/homepage'
import { Plus, FileCode, FileText, ChevronDown, ChevronRight, Palette, File, Settings, Loader, Package, History } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { getApiBase } from '@/api/request'
import ConfirmDialog from './ConfirmDialog.vue'
import PromptDialog from './PromptDialog.vue'
import BuildHistoryModal from './BuildHistoryModal.vue'

const store = useHomepageStore()
const expanded = ref({ files: true, docs: true })
const confirmOpen = ref(false)
const confirmData = ref({ title: '', desc: '', danger: false, confirmText: '确认', onConfirm: () => {} })
const addFileDialog = ref(false)
const addDocDialog = ref(false)

const building = ref(false)
const buildProgress = ref(0)
const buildMessage = ref('')
const buildDialogOpen = ref(false)
const buildLogs = ref<string[]>([])
const logBoxRef = ref<HTMLPreElement | null>(null)
const historyOpen = ref(false)
let buildEventSource: EventSource | null = null

onMounted(async () => {
  await Promise.all([store.fetchFiles(), store.fetchDocuments(), store.fetchSettings()])
})

function selectFile(file: any) {
  store.currentDoc = null
  store.showSettings = false
  store.currentFile = file
}

async function selectDoc(doc: any) {
  store.currentFile = null
  store.showSettings = false
  await store.fetchDocument(doc.slug)
}

function openSettings() {
  store.currentFile = null
  store.currentDoc = null
  store.showSettings = true
}

function handleDeleteFile(file: any) {
  confirmData.value = {
    title: '删除模板文件',
    desc: `确定删除 "${file.fileName}" 吗？该操作将同时删除磁盘上的文件。`,
    danger: true,
    confirmText: '删除',
    onConfirm: async () => {
      const res = await store.deleteFile(file.id)
      if (res.code === 200) toast.success(`已删除 ${file.fileName}`)
      else toast.error(res.message || '删除失败')
    }
  }
  confirmOpen.value = true
}

function handleDeleteDoc(doc: any) {
  confirmData.value = {
    title: '删除首屏文档',
    desc: `确定删除 "${doc.title}" 吗？该操作不可撤销。`,
    danger: true,
    confirmText: '删除',
    onConfirm: async () => {
      const res = await store.deleteDocument(doc.id)
      if (res.code === 200) toast.success(`已删除 ${doc.title}`)
      else toast.error(res.message || '删除失败')
    }
  }
  confirmOpen.value = true
}

async function handleCreateFile(data: { slug: string; title: string }) {
  const hasExt = /\.(vue|css|md|js|ts)$/i.test(data.slug)
  const fileName = hasExt ? data.slug : data.slug + '.vue'
  const ext = fileName.substring(fileName.lastIndexOf('.')).toLowerCase()
  const fileType = ext === '.css' ? 'CSS' : ext === '.md' ? 'MD' : 'VUE'
  const basePath = fileType === 'CSS'
    ? '.vitepress/theme/'
    : fileType === 'MD'
    ? ''
    : '.vitepress/theme/components/'
  const res = await store.createFile({
    fileName,
    filePath: basePath + fileName,
    fileType,
    description: data.title,
    content: fileType === 'VUE'
      ? '<script setup>\n</' + 'script>\n\n<template>\n  <div></div>\n</template>\n\n<style scoped>\n</style>\n'
      : fileType === 'CSS'
      ? '/* ' + data.title + ' */\n'
      : '---\nlayout: home\n---\n',
    sortOrder: store.files.length,
  })
  if (res.code === 200) toast.success(`已创建 ${fileName}`)
  else toast.error(res.message || '创建失败')
}

const DOC_CATEGORIES = [
  { code: 'docs', name: '文档' },
  { code: 'about', name: '关于' },
  { code: 'resources', name: '资源' },
  { code: 'products', name: '相关产品' },
  { code: 'help', name: '帮助' },
  { code: 'legal', name: '协议' },
]

// 首屏文档按 filePath 的分类目录（footer/<code>/）分组展示
const docGroups = computed(() => {
  const map = new Map<string, { code: string; name: string; items: any[] }>()
  for (const doc of store.documents) {
    const fp = String(doc.filePath || '').replace(/\\/g, '/')
    const m = fp.match(/^footer\/([^/]+)\//)
    const code = m && m[1] ? m[1] : 'misc'
    if (!map.has(code)) {
      const cat = DOC_CATEGORIES.find(c => c.code === code)
      map.set(code, { code, name: cat ? cat.name : '未分类', items: [] })
    }
    map.get(code)!.items.push(doc)
  }
  const order = DOC_CATEGORIES.map(c => c.code)
  return [...map.values()].sort((a, b) => {
    const ai = order.indexOf(a.code)
    const bi = order.indexOf(b.code)
    return (ai === -1 ? 99 : ai) - (bi === -1 ? 99 : bi)
  })
})

const groupExpanded = ref<Record<string, boolean>>({})
function isGroupExpanded(code: string) {
  return groupExpanded.value[code] !== false
}
function toggleGroup(code: string) {
  groupExpanded.value[code] = !isGroupExpanded(code)
}

async function handleCreateDoc(data: { slug: string; title: string; category?: string }) {
  const category = data.category || 'docs'
  const res = await store.createDocument({
    title: data.title,
    slug: data.slug,
    filePath: `footer/${category}/${data.slug}.md`,
    content: '',
    sortOrder: store.documents.length,
  })
  if (res.code === 200) toast.success(`已创建 ${data.title}`)
  else toast.error(res.message || '创建失败')
}

function handleBuild() {
  confirmData.value = {
    title: '打包站点',
    desc: '将构建首屏站点并下载 ZIP 包，打包过程可能需要几分钟，确定继续吗？',
    danger: false,
    confirmText: '确定',
    onConfirm: () => doBuild(),
  }
  confirmOpen.value = true
}

function doBuild() {
  building.value = true
  buildProgress.value = 0
  buildMessage.value = '准备构建...'
  buildLogs.value = []
  buildDialogOpen.value = true
  confirmOpen.value = false

  const es = new EventSource(`${getApiBase()}/build/events`, { withCredentials: true })
  buildEventSource = es

  es.addEventListener('progress', (e) => {
    try {
      const data = JSON.parse(e.data)
      buildProgress.value = data.progress
      buildMessage.value = data.message
    } catch {}
  })

  es.addEventListener('log', (e) => {
    try {
      const data = JSON.parse(e.data)
      if (typeof data.message === 'string') {
        buildLogs.value.push(data.message)
        nextTick(() => {
          if (logBoxRef.value) logBoxRef.value.scrollTop = logBoxRef.value.scrollHeight
        })
      }
    } catch {}
  })

  es.addEventListener('done', (e) => {
    es.close()
    buildEventSource = null
    buildProgress.value = 100
    buildMessage.value = '构建成功，正在下载...'
    downloadZip()
  })

  es.addEventListener('error', (e: any) => {
    es.close()
    buildEventSource = null
    if (building.value) {
      const msg = e?.data ? JSON.parse(e.data).message : '构建失败'
      buildMessage.value = msg
      toast.error(msg)
      setTimeout(() => {
        building.value = false
        buildDialogOpen.value = false
      }, 1500)
    }
  })

  es.onerror = () => {
    es.close()
    buildEventSource = null
    if (building.value) {
      toast.error('构建连接失败')
      building.value = false
      buildDialogOpen.value = false
    }
  }
}

function cancelBuild() {
  if (buildEventSource) {
    buildEventSource.close()
    buildEventSource = null
  }
  building.value = false
  buildDialogOpen.value = false
  toast.info('已取消打包')
}

async function downloadZip() {
  try {
    const res = await fetch(`${getApiBase()}/build/download`, {
      credentials: 'include',
    })
    if (!res.ok) throw new Error('下载失败')
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'helper-docs.zip'
    a.click()
    URL.revokeObjectURL(url)
    toast.success('打包完成，开始下载')
  } catch (e: any) {
    toast.error('下载失败: ' + e.message)
  }
  building.value = false
  buildDialogOpen.value = false
}
</script>

<template>
  <div class="flex-1 overflow-hidden flex flex-col">
    <div class="sidebar-tree-header">
      <span>首屏管理</span>
    </div>

    <div class="flex-1 overflow-y-auto py-2">
      <!-- 站点配置 -->
      <div class="mb-1">
        <button
          type="button"
          class="sidebar-cat-item"
          aria-label="打开站点配置"
          :class="{ active: store.showSettings }"
          :aria-pressed="store.showSettings"
          @click="openSettings()"
        >
          <Settings :size="16" class="text-primary shrink-0" />
          <span class="flex-1 truncate font-medium">站点配置</span>
        </button>
      </div>

      <!-- 模板文件 -->
      <div class="mb-1">
        <div class="sidebar-group-row">
          <button
            type="button"
            class="sidebar-cat-item"
            :aria-expanded="expanded.files"
            aria-controls="homepage-template-files"
            @click="expanded.files = !expanded.files"
          >
            <ChevronRight :size="14" v-if="!expanded.files" />
            <ChevronDown :size="14" v-else />
            <Palette :size="16" class="text-primary shrink-0" />
            <span class="flex-1 truncate font-medium">模板文件</span>
          </button>
          <button
            type="button"
            @click.stop="addFileDialog = true"
            aria-label="新增模板文件"
            class="sidebar-row-action"
            title="新增模板文件"
          >
            <Plus :size="14" />
          </button>
        </div>

        <div v-if="expanded.files" id="homepage-template-files">
          <button
            v-for="file in store.files"
            :key="file.id"
            type="button"
            class="sidebar-doc-item"
            :class="{ active: store.currentFile?.id === file.id }"
            :aria-pressed="store.currentFile?.id === file.id"
            @click="selectFile(file)"
            @contextmenu.prevent="handleDeleteFile(file)"
          >
            <FileCode :size="14" class="shrink-0 opacity-70" />
            <span class="flex-1 truncate">{{ file.fileName }}</span>
            <span class="text-[10px] text-text-faint">{{ file.fileType }}</span>
          </button>
        </div>
      </div>

      <!-- 首屏文档 -->
      <div>
        <div class="sidebar-group-row">
          <button
            type="button"
            class="sidebar-cat-item"
            :aria-expanded="expanded.docs"
            aria-controls="homepage-documents"
            @click="expanded.docs = !expanded.docs"
          >
            <ChevronRight :size="14" v-if="!expanded.docs" />
            <ChevronDown :size="14" v-else />
            <FileText :size="16" class="text-primary shrink-0" />
            <span class="flex-1 truncate font-medium">首屏文档</span>
          </button>
          <button
            type="button"
            @click.stop="addDocDialog = true"
            aria-label="新增首屏文档"
            class="sidebar-row-action"
            title="新增首屏文档"
          >
            <Plus :size="14" />
          </button>
        </div>

        <div v-if="expanded.docs" id="homepage-documents">
          <div v-for="group in docGroups" :key="group.code">
            <button
              type="button"
              class="sidebar-cat-item"
              :aria-expanded="isGroupExpanded(group.code)"
              :aria-controls="'homepage-docs-' + group.code"
              @click="toggleGroup(group.code)"
            >
              <ChevronRight :size="14" v-if="!isGroupExpanded(group.code)" />
              <ChevronDown :size="14" v-else />
              <span class="flex-1 truncate font-medium">{{ group.name }}</span>
              <span class="text-[10px] text-text-faint">{{ group.items.length }}</span>
            </button>
            <div v-if="isGroupExpanded(group.code)" :id="'homepage-docs-' + group.code">
              <button
                v-for="doc in group.items"
                :key="doc.id"
                type="button"
                class="sidebar-doc-item"
                :class="{ active: store.currentDoc?.id === doc.id }"
                :aria-pressed="store.currentDoc?.id === doc.id"
                @click="selectDoc(doc)"
                @contextmenu.prevent="handleDeleteDoc(doc)"
              >
                <File :size="14" class="shrink-0 opacity-70" />
                <span class="flex-1 truncate">{{ doc.title }}</span>
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Build button -->
    <div class="p-3 border-t border-border flex flex-col gap-2">
      <button
        @click="handleBuild"
        :disabled="building"
        class="sidebar-build-btn"
        :class="{ waiting: building }"
      >
        <Loader :size="16" class="animate-spin" v-if="building" />
        <Package :size="16" v-else />
        {{ building ? '打包中...' : '打包站点' }}
      </button>
      <button
        @click="historyOpen = true"
        class="w-full flex items-center justify-center gap-1.5 py-1.5 text-xs text-text-muted border border-border rounded-md hover:bg-surface-alt hover:text-text cursor-pointer transition-colors"
      >
        <History :size="14" /> 构建历史
      </button>
    </div>

    <!-- Build progress dialog -->
    <div v-if="buildDialogOpen" class="fixed inset-0 z-50 flex items-center justify-center">
      <div class="fixed inset-0 bg-black/30" />
      <div class="relative z-50 bg-surface border border-border rounded-xl shadow-2xl w-full max-w-lg p-6">
        <h3 class="text-lg font-semibold mb-1">打包站点</h3>
        <p class="text-sm text-text-muted mb-4">{{ buildMessage }}</p>
        <div class="w-full h-2 bg-surface-alt rounded-full overflow-hidden mb-4">
          <div class="h-full bg-primary rounded-full transition-all duration-500 ease-out" :style="{ width: buildProgress + '%' }" />
        </div>
        <pre ref="logBoxRef" class="w-full max-h-52 overflow-auto mb-4 p-3 text-[11px] leading-relaxed font-mono bg-surface-alt border border-border rounded-md text-text-muted whitespace-pre-wrap break-all">{{ buildLogs.length ? buildLogs.join('\n') : '等待构建日志…' }}</pre>
        <div class="flex items-center justify-between">
          <span class="text-sm font-medium text-primary">{{ buildProgress }}%</span>
          <button @click="cancelBuild"
            class="px-4 py-1.5 text-sm text-text-muted border border-border rounded-md hover:bg-surface-alt cursor-pointer transition-colors">
            取消
          </button>
        </div>
      </div>
    </div>

    <BuildHistoryModal :open="historyOpen" @close="historyOpen = false" />

    <ConfirmDialog
      :open="confirmOpen"
      :title="confirmData.title"
      :description="confirmData.desc"
      :danger="confirmData.danger"
      :confirmText="confirmData.confirmText"
      @confirm="confirmData.onConfirm(); confirmOpen = false"
      @cancel="confirmOpen = false"
    />

    <PromptDialog
      :open="addFileDialog"
      title="新增模板文件"
      @confirm="handleCreateFile($event as any); addFileDialog = false"
      @close="addFileDialog = false"
    />

    <PromptDialog
      :open="addDocDialog"
      title="新增首屏文档"
      :show-category="true"
      :categories="DOC_CATEGORIES"
      @confirm="handleCreateDoc($event as any); addDocDialog = false"
      @close="addDocDialog = false"
    />
  </div>
</template>
