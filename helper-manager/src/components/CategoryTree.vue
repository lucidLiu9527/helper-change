<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { useDocStore } from '@/stores/document'
import { Plus, FolderOpen, FileText, ChevronDown, ChevronRight, Package, Loader, History } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { getApiBase } from '@/api/request'
import CategoryDialog from './CategoryDialog.vue'
import ConfirmDialog from './ConfirmDialog.vue'
import PromptDialog from './PromptDialog.vue'
import ContextMenu from './ContextMenu.vue'
import BuildHistoryModal from './BuildHistoryModal.vue'

const store = useDocStore()
const expanded = ref<Set<string>>(new Set())
const building = ref(false)
const buildProgress = ref(0)
const buildMessage = ref('')
const buildDialogOpen = ref(false)
const buildLogs = ref<string[]>([])
const logBoxRef = ref<HTMLPreElement | null>(null)
const historyOpen = ref(false)
let buildEventSource: EventSource | null = null
const catDialogOpen = ref(false)
const editingCat = ref<any>(null)
const confirmOpen = ref(false)
const confirmData = ref({ title: '', desc: '', danger: false, confirmText: '确认', onConfirm: () => {} })
const docAddOpen = ref(false)
const contextMenu = ref({ show: false, x: 0, y: 0, items: [] as any[] })

function toggleExpand(code: string) {
  if (expanded.value.has(code)) {
    expanded.value.delete(code)
    if (store.currentCat?.code === code) {
      store.currentCat = null
      store.currentDoc = null
    }
  } else {
    expanded.value.add(code)
    store.fetchDocuments(code)
    if (store.currentCat?.code !== code) {
      const cat = store.categories.find(c => c.code === code)
      if (cat) store.currentCat = cat
    }
  }
}

async function selectCategory(cat: any) {
  store.currentCat = cat
  expanded.value.add(cat.code)
  await store.fetchDocuments(cat.code)
}

async function selectDoc(code: string, slug: string) {
  await store.fetchDocument(code, slug)
}

function openAdd() {
  editingCat.value = null
  catDialogOpen.value = true
}

function openEdit(cat: any) {
  editingCat.value = { ...cat }
  catDialogOpen.value = true
}

function handleDelete(cat: any) {
  confirmData.value = {
    title: '删除分类',
    desc: `确定删除分类 "${cat.name}" 吗？该操作不可撤销。`,
    danger: true,
    confirmText: '删除',
    onConfirm: async () => {
      expanded.value.delete(cat.code)
      const res = await store.deleteCategory(cat.id)
      if (res.code === 200) {
        toast.success(`已删除分类 "${cat.name}"`)
      } else {
        toast.error(res.message || '删除失败')
      }
    }
  }
  confirmOpen.value = true
}

function handleCatSaved() {
  catDialogOpen.value = false
  toast.success(editingCat.value ? '分类已更新' : '分类已创建')
}

function openAddDoc() {
  docAddOpen.value = true
}

function onCatContextMenu(e: MouseEvent, cat: any) {
  e.preventDefault()
  selectCategory(cat)
  contextMenu.value = {
    show: true, x: e.clientX, y: e.clientY,
    items: [
      { label: '新增文档', icon: 'add', action: () => { docAddOpen.value = true } },
      { label: '编辑分类', icon: 'edit', action: () => { editingCat.value = { ...cat }; catDialogOpen.value = true } },
      { label: '删除分类', icon: 'delete', danger: true, action: () => handleDelete(cat) },
    ]
  }
}

function onDocContextMenu(e: MouseEvent, cat: any, doc: any) {
  e.preventDefault()
  selectCategory(cat)
  contextMenu.value = {
    show: true, x: e.clientX, y: e.clientY,
    items: [
      { label: '删除文档', icon: 'delete', danger: true, action: () => handleDeleteDoc(doc) },
    ]
  }
}

async function handleCreateDoc(data: { slug: string; title: string }) {
  if (!store.currentCat) return
  const res = await store.createDocument(store.currentCat.id, { title: data.title, slug: data.slug, content: '' })
  if (res.code === 200) {
    toast.success(`已创建文档 "${data.title}"`)
  } else {
    toast.error(res.message || '创建失败')
  }
}

function handleBuild() {
  if (store.hasUnsavedWork) {
    toast.error('请先保存当前文档后再打包')
    return
  }
  confirmData.value = {
    title: '打包站点',
    desc: '将构建文档站点并下载 ZIP 包，打包过程可能需要几分钟，确定继续吗？',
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

function handleDeleteDoc(doc: any) {
  confirmData.value = {
    title: '删除文档',
    desc: `确定删除文档 "${doc.title}" 吗？该操作不可撤销。`,
    danger: true,
    confirmText: '删除',
    onConfirm: async () => {
      const res = await store.deleteDocument(doc.id)
      if (res.code === 200) {
        toast.success(`已删除文档 "${doc.title}"`)
      } else {
        toast.error(res.message || '删除失败')
      }
    }
  }
  confirmOpen.value = true
}
</script>

<template>
  <div class="flex-1 overflow-hidden flex flex-col">
    <div class="sidebar-tree-header">
      <span>目录</span>
      <button
        @click="openAdd"
        class="p-1.5 rounded-md text-text-muted hover:text-text hover:bg-bg transition-colors cursor-pointer"
        title="新增分类"
      >
        <Plus :size="16" />
      </button>
    </div>

    <div class="flex-1 overflow-y-auto py-2">
      <div v-for="cat in store.categories" :key="cat.id">
        <div
          class="sidebar-cat-item"
          :class="{ active: store.currentCat?.id === cat.id }"
          @click="selectCategory(cat)"
          @contextmenu="onCatContextMenu($event, cat)"
        >
          <button @click.stop="toggleExpand(cat.code)" class="p-0.5 text-text-muted hover:text-text cursor-pointer">
            <ChevronRight :size="14" v-if="!expanded.has(cat.code)" />
            <ChevronDown :size="14" v-else />
          </button>
          <FolderOpen :size="16" class="text-primary shrink-0" />
          <span class="flex-1 truncate ml-1">{{ cat.name }}</span>
        </div>

        <div v-if="expanded.has(cat.code)">
          <div
            v-for="doc in store.getDocuments(cat.code)"
            :key="doc.id"
            class="sidebar-doc-item"
            :class="{ active: store.currentDoc?.id === doc.id }"
            @click="selectDoc(cat.code, doc.slug)"
            @contextmenu="onDocContextMenu($event, cat, doc)"
          >
            <FileText :size="14" class="shrink-0 opacity-70" />
            <span class="flex-1 truncate">{{ doc.title }}</span>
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

    <CategoryDialog
      :open="catDialogOpen"
      :category="editingCat"
      @close="catDialogOpen = false"
      @saved="handleCatSaved"
    />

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
      :open="docAddOpen"
      @confirm="handleCreateDoc($event as any); docAddOpen = false"
      @close="docAddOpen = false"
    />

    <ContextMenu
      v-if="contextMenu.show"
      :x="contextMenu.x"
      :y="contextMenu.y"
      :items="contextMenu.items"
      @close="contextMenu.show = false"
    />
  </div>
</template>
