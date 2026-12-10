<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useHomepageStore } from '@/stores/homepage'
import { Save, Loader, Plus, Trash2, GripVertical, Upload, Folder, FolderOpen, ChevronRight, File as FileIcon, ImageIcon } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import { fetchPublicAssets, uploadPublicAsset, deletePublicAsset } from '@/api/homepage'
import ConfirmDialog from './ConfirmDialog.vue'

const store = useHomepageStore()
const settingsSaving = ref(false)

// Settings form state
const siteTitle = ref('')
const siteDescription = ref('')
const siteIconSvg = ref('')
const siteIconPng = ref('')
const siteSearch = ref(true)
const siteDarkMode = ref(true)
const navItems = ref<{ text: string; link: string }[]>([])
const showAddNav = ref(false)
const newNavText = ref('')
const newNavLink = ref('')

// Public assets state
const publicFiles = ref<string[]>([])
const uploadingPublic = ref(false)
const expandedDirs = ref<Set<string>>(new Set())

// Public assets dialog state
const showPublicAssetsDialog = ref(false)

// Upload dialog state
const showUploadDialog = ref(false)
const uploadFile = ref<globalThis.File | null>(null)
const uploadPath = ref('')
const selectedUploadDir = ref('')
const editingFileName = ref('')
const fileExtension = ref('')
const fileNameError = ref('')
const deletePublicDialog = ref(false)
const pendingPublicDeletePath = ref('')

// Sync settings from store
function syncSettingsForm() {
  for (const s of store.settings) {
    const v = s.settingValue || ''
    switch (s.settingKey) {
      case 'site_title': siteTitle.value = v; break
      case 'site_description': siteDescription.value = v; break
      case 'site_icon_svg': siteIconSvg.value = v; break
      case 'site_icon_png': siteIconPng.value = v; break
      case 'site_search': siteSearch.value = v === 'true'; break
      case 'site_dark_mode': siteDarkMode.value = v !== 'false'; break
      case 'site_nav':
        try { navItems.value = JSON.parse(v) } catch { navItems.value = [] }
        break
    }
  }
}

watch(() => store.settings, () => syncSettingsForm(), { deep: true, immediate: true })

// Load public files on mount
async function loadPublicFiles() {
  const res = await fetchPublicAssets()
  if (res.code === 200) publicFiles.value = res.data
}

loadPublicFiles()

// Tree node interface
interface TreeNode {
  name: string
  path?: string
  children?: TreeNode[]
  level?: number
}

const publicFileTree = computed<TreeNode[]>(() => {
  const root: TreeNode[] = []
  for (const file of publicFiles.value) {
    const parts = file.split('/')
    let current = root
    for (let i = 0; i < parts.length; i++) {
      const part = parts[i]
      if (!part) continue
      let node = current.find(n => n.name === part)
      if (!node) {
        const nextNode: TreeNode = i === parts.length - 1
          ? { name: part, path: file, level: i }
          : { name: part, children: [], level: i }
        current.push(nextNode)
        node = nextNode
      }
      current = node.children || []
    }
  }
  const sortNodes = (arr: TreeNode[]) => {
    arr.sort((a, b) => {
      if (a.children && !b.children) return -1
      if (!a.children && b.children) return 1
      return a.name.localeCompare(b.name)
    })
    arr.forEach(n => n.children && sortNodes(n.children))
  }
  sortNodes(root)
  return root
})

const allDirPaths = computed(() => {
  const dirs: string[] = []
  const collect = (nodes: TreeNode[], prefix: string) => {
    for (const node of nodes) {
      if (node.children) {
        const path = prefix ? `${prefix}/${node.name}` : node.name
        dirs.push(path)
        collect(node.children, path)
      }
    }
  }
  collect(publicFileTree.value, '')
  return dirs
})

function toggleDir(path: string) {
  const s = new Set(expandedDirs.value)
  if (s.has(path)) s.delete(path)
  else s.add(path)
  expandedDirs.value = s
}

// Settings save
async function saveSettings() {
  settingsSaving.value = true
  try {
    const data: Record<string, string> = {
      site_title: siteTitle.value,
      site_description: siteDescription.value,
      site_icon_svg: siteIconSvg.value,
      site_icon_png: siteIconPng.value,
      site_search: siteSearch.value ? 'true' : 'false',
      site_dark_mode: siteDarkMode.value ? 'true' : 'false',
      site_nav: JSON.stringify(navItems.value),
    }
    const res = await store.saveSettings(data)
    if (res.code === 200) {
      toast.success('站点配置已保存')
    } else {
      toast.error(res.message || '保存失败')
    }
  } catch {
    toast.error('保存失败')
  }
  settingsSaving.value = false
}

// Nav management
function addNavItem() {
  if (!newNavText.value.trim() || !newNavLink.value.trim()) return
  navItems.value.push({ text: newNavText.value.trim(), link: newNavLink.value.trim() })
  newNavText.value = ''
  newNavLink.value = ''
  showAddNav.value = false
}

function removeNavItem(index: number) {
  navItems.value.splice(index, 1)
}

// Upload functions
function openUploadDialog() {
  uploadFile.value = null
  uploadPath.value = ''
  selectedUploadDir.value = ''
  editingFileName.value = ''
  fileExtension.value = ''
  fileNameError.value = ''
  showUploadDialog.value = true
}

function getFileExtension(filename: string): string {
  const dotIndex = filename.lastIndexOf('.')
  return dotIndex > 0 ? filename.substring(dotIndex) : ''
}

function getFileNameWithoutExt(filename: string): string {
  const dotIndex = filename.lastIndexOf('.')
  return dotIndex > 0 ? filename.substring(0, dotIndex) : filename
}

function onSelectUploadFile(e: Event) {
  const input = e.target as HTMLInputElement
  if (input.files?.[0]) {
    uploadFile.value = input.files[0]
    const originalName = input.files[0].name
    fileExtension.value = getFileExtension(originalName)
    if (selectedUploadDir.value) {
      uploadPath.value = `${selectedUploadDir.value}/${originalName}`
    } else {
      uploadPath.value = originalName
    }
    editingFileName.value = getFileNameWithoutExt(originalName)
    checkFileExists()
  }
}

function selectUploadDir(dirPath: string) {
  selectedUploadDir.value = dirPath
  if (editingFileName.value || uploadFile.value) {
    const fileName = editingFileName.value + fileExtension.value || uploadFile.value?.name || ''
    if (fileName) {
      uploadPath.value = dirPath ? `${dirPath}/${fileName}` : fileName
      checkFileExists()
    }
  } else {
    uploadPath.value = dirPath ? `${dirPath}/` : ''
  }
}

function checkFileExists() {
  fileNameError.value = ''
  if (!uploadPath.value) return
  if (publicFiles.value.includes(uploadPath.value)) {
    fileNameError.value = '该文件名在当前目录下已存在，请修改文件名'
  }
}

function updateFileName(newName: string) {
  editingFileName.value = newName
  const fileName = newName + fileExtension.value
  if (selectedUploadDir.value) {
    uploadPath.value = `${selectedUploadDir.value}/${fileName}`
  } else {
    uploadPath.value = fileName
  }
  checkFileExists()
}

async function confirmUpload() {
  if (!uploadFile.value) return
  if (fileNameError.value) return

  const path = uploadPath.value.trim()
  const lastSlash = path.lastIndexOf('/')
  const subDir = lastSlash > 0 ? path.substring(0, lastSlash) : ''
  const fileName = lastSlash >= 0 ? path.substring(lastSlash + 1) : path

  uploadingPublic.value = true
  try {
    const finalFile = new globalThis.File([uploadFile.value], fileName, { type: uploadFile.value.type })
    const res = await uploadPublicAsset(finalFile, subDir || undefined)
    if (res.code === 200) {
      toast.success(`已上传 ${res.data}`)
      await loadPublicFiles()
      showUploadDialog.value = false
    } else {
      toast.error(res.message || '上传失败')
    }
  } catch (e: any) {
    toast.error('上传失败: ' + (e.message || String(e)))
  }
  uploadingPublic.value = false
}

function cancelUpload() {
  showUploadDialog.value = false
  uploadFile.value = null
  uploadPath.value = ''
  selectedUploadDir.value = ''
  editingFileName.value = ''
  fileExtension.value = ''
  fileNameError.value = ''
}

function requestDeletePublicFile(path: string) {
  pendingPublicDeletePath.value = path
  deletePublicDialog.value = true
}

async function confirmDeletePublicFile() {
  const path = pendingPublicDeletePath.value
  if (!path) return
  const res = await deletePublicAsset(path)
  if (res.code === 200) {
    toast.success(`已删除 ${path}`)
    await loadPublicFiles()
  } else {
    toast.error(res.message || '删除失败')
  }
  pendingPublicDeletePath.value = ''
  deletePublicDialog.value = false
}

// TreeItem component
import { h, defineComponent } from 'vue'
const TreeItem: any = defineComponent({
  name: 'TreeItem',
  props: {
    node: { type: Object as () => TreeNode, required: true },
    parentPath: { type: String, default: '' },
    expandedDirs: { type: Object as () => Set<string>, required: true }
  },
  emits: ['toggle', 'delete'],
  setup(props, { emit }) {
    const path = computed(() => props.parentPath ? `${props.parentPath}/${props.node.name}` : props.node.name)
    const isExpanded = computed(() => props.expandedDirs.has(path.value))
    return () => {
      const node = props.node
      if (node.children) {
        return h('div', {}, [
          h('button', {
            type: 'button',
            class: 'w-full flex items-center gap-2 px-3 py-2 bg-surface-alt border-b border-border cursor-pointer hover:bg-surface select-none text-left',
            'aria-expanded': isExpanded.value,
            onClick: () => emit('toggle', path.value)
          }, [
            h(isExpanded.value ? FolderOpen : Folder, { size: 14, class: 'text-primary shrink-0' }),
            h(ChevronRight, { size: 12, class: `text-text-muted shrink-0 transition-transform ${isExpanded.value ? 'rotate-90' : ''}` }),
            h('span', { class: 'text-sm font-medium text-text' }, `${node.name}/`),
            h('span', { class: 'text-xs text-text-muted ml-auto' }, `${node.children!.length} 项`)
          ]),
          isExpanded.value
            ? h('div', { class: 'pl-4 border-b border-border' },
                node.children!.map(child => h(TreeItem, {
                  node: child,
                  parentPath: path.value,
                  expandedDirs: props.expandedDirs,
                  onToggle: (p: string) => emit('toggle', p),
                  onDelete: (p: string) => emit('delete', p)
                }))
              )
            : null
        ])
      } else {
        const isImage = /\.(png|jpg|jpeg|gif|svg|webp)$/i.test(node.name)
        return h('div', { class: 'flex items-center gap-2 px-3 py-2 hover:bg-surface-alt border-b border-border last:border-b-0 group' }, [
          h(isImage ? ImageIcon : FileIcon, { size: 14, class: 'text-text-muted shrink-0' }),
          h('span', { class: 'flex-1 text-sm text-text truncate' }, node.name),
          h('button', {
            type: 'button',
            class: 'p-1 rounded text-text-muted hover:text-red-500 hover:bg-red-50 cursor-pointer opacity-0 group-hover:opacity-100 transition-all',
            'aria-label': `删除公共资源 ${node.name}`,
            onClick: () => emit('delete', node.path)
          }, [h(Trash2, { size: 14 })])
        ])
      }
    }
  }
})
</script>

<template>
  <div class="flex-1 flex flex-col min-h-0">
    <!-- Toolbar -->
    <div class="flex items-center justify-between px-4 py-2 border-b border-border bg-surface">
      <span class="text-sm font-medium text-text">站点配置</span>
      <button @click="saveSettings" :disabled="settingsSaving"
        class="flex items-center gap-1.5 px-3 py-1.5 text-sm rounded-md cursor-pointer transition-all font-medium text-white bg-primary hover:bg-primary-dark disabled:opacity-50">
        <Loader :size="14" class="animate-spin" v-if="settingsSaving" />
        <Save :size="14" v-else />
        保存
      </button>
    </div>

    <!-- Settings Form -->
    <div class="flex-1 overflow-y-auto p-6 space-y-6">
      <!-- 基础信息 -->
      <section>
        <h4 class="text-sm font-semibold text-text mb-3">基础信息</h4>
        <div class="grid grid-cols-2 gap-4">
          <div>
            <label for="site-title" class="block text-xs font-medium text-text-muted mb-1">站点标题</label>
            <input id="site-title" v-model="siteTitle" class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:border-primary" />
          </div>
          <div>
            <label for="site-description" class="block text-xs font-medium text-text-muted mb-1">站点描述</label>
            <input id="site-description" v-model="siteDescription" class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:border-primary" />
          </div>
          <div>
            <label for="site-icon-svg" class="block text-xs font-medium text-text-muted mb-1">SVG 图标路径</label>
            <input id="site-icon-svg" v-model="siteIconSvg" class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:border-primary" />
          </div>
          <div>
            <label for="site-icon-png" class="block text-xs font-medium text-text-muted mb-1">PNG 图标路径</label>
            <input id="site-icon-png" v-model="siteIconPng" class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:border-primary" />
          </div>
        </div>
      </section>

      <!-- 导航菜单 -->
      <section>
        <div class="flex items-center justify-between mb-3">
          <h4 class="text-sm font-semibold text-text">导航菜单</h4>
          <button @click="showAddNav = true" class="flex items-center gap-1 px-2 py-1 text-xs rounded-md text-primary bg-primary-bg hover:bg-primary-bg/80 cursor-pointer font-medium">
            <Plus :size="12" /> 添加
          </button>
        </div>

        <div v-if="showAddNav" class="flex gap-2 mb-3 p-3 bg-surface-alt rounded-lg">
          <input v-model="newNavText" placeholder="文字 (如：首页)" class="flex-1 px-2 py-1.5 border border-border rounded text-sm focus:outline-none focus:border-primary" @keydown.enter="addNavItem" />
          <input v-model="newNavLink" placeholder="链接 (如：/)" class="flex-1 px-2 py-1.5 border border-border rounded text-sm focus:outline-none focus:border-primary" @keydown.enter="addNavItem" />
          <button @click="addNavItem" class="px-3 py-1.5 text-xs bg-primary text-white rounded cursor-pointer hover:bg-primary-dark">确认</button>
          <button @click="showAddNav = false" class="px-3 py-1.5 text-xs text-text-muted rounded cursor-pointer hover:bg-surface-alt">取消</button>
        </div>

        <div v-if="navItems.length === 0" class="text-xs text-text-muted py-2">暂无导航项</div>
        <div v-for="(item, index) in navItems" :key="index"
          class="flex items-center gap-2 px-3 py-2 mb-1 rounded-lg border border-border bg-surface hover:bg-surface-alt group">
          <GripVertical :size="14" class="text-text-muted shrink-0 opacity-0 group-hover:opacity-100 transition-opacity" />
          <input v-model="item.text" class="text-sm font-medium w-24 px-1 py-0.5 border border-transparent hover:border-border focus:border-primary rounded bg-transparent focus:outline-none" />
          <input v-model="item.link" class="text-xs text-text-muted flex-1 px-1 py-0.5 border border-transparent hover:border-border focus:border-primary rounded bg-transparent focus:outline-none truncate" />
          <button type="button" @click="removeNavItem(index)" class="p-1 rounded text-text-muted hover:text-red-500 hover:bg-red-50 cursor-pointer opacity-0 group-hover:opacity-100 transition-all" :aria-label="`删除导航项 ${item.text || index + 1}`">
            <Trash2 :size="14" />
          </button>
        </div>
      </section>

      <!-- 功能开关 -->
      <section>
        <h4 class="text-sm font-semibold text-text mb-3">功能开关</h4>
        <div class="space-y-3">
          <div class="flex items-center justify-between px-4 py-3 rounded-lg border border-border bg-surface">
            <div>
              <p class="text-sm font-medium">搜索功能</p>
              <p class="text-xs text-text-muted">启用站点本地搜索框</p>
            </div>
            <button
              type="button"
              role="switch"
              :aria-checked="siteSearch"
              aria-label="搜索功能"
              class="settings-switch"
              :class="{ active: siteSearch }"
              @click="siteSearch = !siteSearch"
            >
              <span class="settings-switch-thumb" />
            </button>
          </div>

          <div class="flex items-center justify-between px-4 py-3 rounded-lg border border-border bg-surface">
            <div>
              <p class="text-sm font-medium">日夜主题切换</p>
              <p class="text-xs text-text-muted">显示亮色/暗色模式切换按钮</p>
            </div>
            <button
              type="button"
              role="switch"
              :aria-checked="siteDarkMode"
              aria-label="日夜主题切换"
              class="settings-switch"
              :class="{ active: siteDarkMode }"
              @click="siteDarkMode = !siteDarkMode"
            >
              <span class="settings-switch-thumb" />
            </button>
          </div>
        </div>
      </section>

      <!-- 公共资源管理入口 -->
      <section>
        <h4 class="text-sm font-semibold text-text mb-3">公共资源</h4>
        <button @click="showPublicAssetsDialog = true"
          class="w-full flex items-center justify-between px-4 py-3 rounded-lg border border-border bg-surface hover:bg-surface-alt transition-colors cursor-pointer">
          <div class="flex items-center gap-2">
            <Folder :size="16" class="text-primary" />
            <span class="text-sm text-text">管理 public 目录下的静态文件</span>
          </div>
          <div class="flex items-center gap-2">
            <span class="text-xs text-text-muted">{{ publicFiles.length }} 个文件</span>
            <ChevronRight :size="14" class="text-text-muted" />
          </div>
        </button>
      </section>
    </div>

    <!-- Public Assets Dialog -->
    <div v-if="showPublicAssetsDialog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/30" @click.self="showPublicAssetsDialog = false">
      <div class="bg-surface border border-border rounded-xl shadow-xl w-full max-w-lg h-[500px] overflow-hidden flex flex-col">
        <div class="px-5 py-4 border-b border-border flex items-center justify-between shrink-0">
          <h3 class="text-base font-semibold text-text">公共资源管理</h3>
          <div class="flex items-center gap-2">
            <button @click="openUploadDialog" class="flex items-center gap-1 px-2.5 py-1.5 text-xs rounded-md text-primary bg-primary-bg hover:bg-primary-bg/80 cursor-pointer font-medium">
              <Upload :size="12" />
              上传
            </button>
            <button @click="showPublicAssetsDialog = false" class="p-1 rounded text-text-muted hover:text-text hover:bg-surface-alt cursor-pointer">
              <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
            </button>
          </div>
        </div>

        <div class="p-5 flex-1 overflow-y-auto min-h-0">
          <p class="text-xs text-text-muted mb-3">管理 public 目录下的静态文件，预览时会自动加载。点击文件夹展开。</p>
          <div v-if="publicFiles.length === 0" class="text-xs text-text-muted py-4 text-center">暂无公共文件</div>
          <div v-else class="border border-border rounded-lg overflow-hidden">
            <TreeItem v-for="node in publicFileTree" :key="node.name" :node="node" parent-path=""
              :expanded-dirs="expandedDirs" @toggle="toggleDir" @delete="requestDeletePublicFile" />
          </div>
        </div>
      </div>
    </div>

    <!-- Upload Dialog -->
    <div v-if="showUploadDialog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/30" @click.self="cancelUpload">
      <div class="bg-surface border border-border rounded-xl shadow-xl w-full max-w-md max-h-[80vh] overflow-hidden flex flex-col">
        <div class="px-5 py-4 border-b border-border">
          <h3 class="text-base font-semibold text-text">上传文件到 public 目录</h3>
        </div>

        <div class="p-5 space-y-4 overflow-y-auto flex-1">
          <div>
            <label class="block text-xs font-medium text-text-muted mb-1.5">选择文件</label>
            <div class="flex items-center gap-2">
              <input type="file" @change="onSelectUploadFile" class="text-sm file:mr-3 file:py-1.5 file:px-3 file:rounded-md file:border-0 file:text-xs file:bg-primary file:text-white file:cursor-pointer cursor-pointer" />
              <span v-if="uploadFile" class="text-xs text-text truncate max-w-[120px]">{{ uploadFile.name }}</span>
            </div>
          </div>

          <div>
            <label class="block text-xs font-medium text-text-muted mb-1.5">选择目录</label>
            <div class="flex flex-wrap gap-1.5">
              <button @click="selectUploadDir('')"
                :class="['px-2 py-0.5 text-xs rounded transition-colors', selectedUploadDir === '' ? 'bg-primary text-white' : 'bg-surface-alt text-text-muted hover:bg-primary-bg hover:text-primary']">
                根目录/
              </button>
              <button v-for="dir in allDirPaths" :key="dir" @click="selectUploadDir(dir)"
                :class="['px-2 py-0.5 text-xs rounded transition-colors', selectedUploadDir === dir ? 'bg-primary text-white' : 'bg-surface-alt text-text-muted hover:bg-primary-bg hover:text-primary']">
                {{ dir }}/
              </button>
            </div>
          </div>

          <div v-if="uploadFile">
            <label class="block text-xs font-medium text-text-muted mb-1.5">文件名（可修改）</label>
            <div class="flex items-center gap-2">
              <input v-model="editingFileName" @input="updateFileName(($event.target as HTMLInputElement).value)"
                class="flex-1 px-3 py-2 text-sm border border-border rounded-md bg-surface focus:outline-none focus:border-primary"
                placeholder="输入文件名" />
              <span class="text-sm text-text-muted font-mono">{{ fileExtension }}</span>
            </div>
            <div v-if="fileNameError" class="flex items-center gap-1 mt-1.5">
              <svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#ef4444" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
              <span class="text-xs text-red-500">{{ fileNameError }}</span>
            </div>
            <p class="text-xs text-text-muted mt-1">文件名可修改，扩展名不可更改</p>
          </div>

          <div class="p-3 bg-surface-alt rounded-lg">
            <p class="text-xs text-text-muted mb-1">最终路径:</p>
            <p class="text-sm text-text font-mono break-all" :class="{ 'text-red-500': fileNameError }">
              {{ uploadPath || '请先选择文件' }}
            </p>
          </div>
        </div>

        <div class="px-5 py-4 border-t border-border flex justify-end gap-2">
          <button @click="cancelUpload" class="px-4 py-2 text-sm text-text-muted hover:text-text rounded-md hover:bg-surface-alt transition-colors">取消</button>
          <button @click="confirmUpload" :disabled="uploadingPublic || !!fileNameError || !uploadFile"
            class="flex items-center gap-1.5 px-4 py-2 text-sm bg-primary text-white rounded-md hover:bg-primary-dark disabled:opacity-50 transition-colors">
            <Loader :size="14" class="animate-spin" v-if="uploadingPublic" />
            <Upload :size="14" v-else />
            {{ uploadingPublic ? '上传中...' : '上传' }}
          </button>
        </div>
      </div>
    </div>

    <ConfirmDialog
      :open="deletePublicDialog"
      title="删除公共资源"
      :description="`确定删除 ${pendingPublicDeletePath} 吗？该操作不可撤销。`"
      confirm-text="删除"
      danger
      @confirm="confirmDeletePublicFile"
      @cancel="deletePublicDialog = false; pendingPublicDeletePath = ''"
    />
  </div>
</template>
