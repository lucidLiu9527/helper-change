<script setup lang="ts">
import { ref, watch, onMounted, shallowRef, onUnmounted, computed } from 'vue'
import { loadModule } from 'vue3-sfc-loader'
import * as Vue from 'vue'
import * as gsapModule from 'gsap'
import * as lucide from 'lucide-vue-next'
import { useHomepageStore } from '@/stores/homepage'

const props = withDefaults(defineProps<{
  /** 独立预览页：全宽布局，使用真实 :root / .dark 样式变量 */
  fullscreen?: boolean
}>(), {
  fullscreen: false,
})

// gsap's default export is the actual gsap object (with .set, .to, .timeline etc.)
// Components use `import gsap from 'gsap'` which resolves to gsapModule.default
const gsap = (gsapModule as any).default || gsapModule

const store = useHomepageStore()
const compiled = shallowRef<any>(null)
const renderKey = ref(0)
const error = ref('')
const previewRoot = ref<HTMLElement>()
let scopedStyleEl: HTMLStyleElement | null = null
let compileVersion = 0

const PREVIEW_FILE_NAMES = ['HomeHero.vue', 'HomeHeroImage.vue', 'HomeFeatures.vue', 'HomeFooter.vue', 'custom.css']

// Site settings for nav bar
const siteTitle = computed(() => {
  const s = store.settings.find(s => s.settingKey === 'site_title')
  return s?.settingValue || '帮助文档'
})
const navItems = computed(() => {
  const s = store.settings.find(s => s.settingKey === 'site_nav')
  try { return JSON.parse(s?.settingValue || '[]') } catch { return [] }
})
const isDark = ref(false)

const previewFileSignature = computed(() =>
  PREVIEW_FILE_NAMES
    .map(name => `${name}:${store.files.find(file => file.fileName === name)?.content || ''}`)
    .join('\n---preview-file---\n'),
)

function withHeroLogoAlias(fileName: string, content: string): string {
  if (fileName !== 'HomeHeroImage.vue') return content
  if (!content.includes('hero-image-container') || content.includes('hero-logo-wrap')) return content
  return content.replace('class="hero-image-container"', 'class="hero-image-container hero-logo-wrap"')
}

// Map store files by fileName for quick lookup
function getFilesMap(): Record<string, string> {
  const map: Record<string, string> = {}
  for (const f of store.files) {
    map[f.fileName] = withHeroLogoAlias(f.fileName, f.content || '')
  }
  return map
}

/** 侧栏预览需隔离变量；独立页使用真实 :root / .dark，完整还原 helper 样式 */
function buildPreviewCSS(raw: string): string {
  if (props.fullscreen) return raw
  return raw.replace(/:root/g, '.homepage-preview').replace(/\.dark/g, '.homepage-preview.dark')
}

function syncDocumentTheme() {
  if (!props.fullscreen) return
  document.documentElement.classList.toggle('dark', isDark.value)
  document.documentElement.style.colorScheme = isDark.value ? 'dark' : 'light'
}

// Build the entry SFC that assembles the full homepage
function buildEntrySFC(filesMap: Record<string, string>): string {
  const imports: string[] = []
  const tags: string[] = []

  if (filesMap['HomeHero.vue']) {
    imports.push("import HomeHero from './HomeHero.vue'")
    tags.push('<HomeHero />')
  }
  if (filesMap['HomeFeatures.vue']) {
    imports.push("import HomeFeatures from './HomeFeatures.vue'")
    tags.push('<HomeFeatures />')
  }
  if (filesMap['HomeFooter.vue']) {
    imports.push("import HomeFooter from './HomeFooter.vue'")
    tags.push('<HomeFooter />')
  }

  return `<script setup>
${imports.join('\n')}
</${'script'}>
<template>
  <div class="homepage-inner">
    ${tags.join('\n    ')}
  </div>
</template>`
}

let debounceTimer: ReturnType<typeof setTimeout> | null = null

function scheduleCompile() {
  if (debounceTimer) clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => doCompile(), 600)
}

async function doCompile() {
  const version = ++compileVersion
  error.value = ''
  const filesMap = getFilesMap()

  // Inject custom.css
  const cssRaw = filesMap['custom.css'] || ''
  if (!scopedStyleEl) {
    scopedStyleEl = document.createElement('style')
    scopedStyleEl.setAttribute('data-sfc-preview-css', 'true')
    document.head.appendChild(scopedStyleEl)
  }
  scopedStyleEl.textContent = buildPreviewCSS(cssRaw)
  syncDocumentTheme()

  // Build entry SFC
  const entryCode = buildEntrySFC(filesMap)

  // Clean up previous styles added by vue3-sfc-loader
  const oldStyles = document.querySelectorAll('style[data-sfc-preview]')
  oldStyles.forEach(s => s.remove())

  const options = {
    moduleCache: Object.assign(Object.create(null), {
      vue: Vue,
      gsap: gsap,
      'lucide-vue-next': lucide,
    }),
    getFile(path: string) {
      const p = path.toString()
      // Entry component
      if (p === '__entry__.vue') {
        return entryCode
      }
      // Resolve relative vue imports like ./HomeHeroImage.vue → HomeHeroImage.vue
      const fileName = p.replace(/^\.\//, '')
      if (filesMap[fileName] !== undefined) {
        return filesMap[fileName]
      }
      // CSS files
      if (fileName === 'custom.css' || fileName.endsWith('.css')) {
        return filesMap[fileName] || ''
      }
      return Promise.reject(new Error(`File not found: ${p}`))
    },
    addStyle(styleStr: string) {
      const style = document.createElement('style')
      style.setAttribute('data-sfc-preview', 'true')
      style.textContent = styleStr
      document.head.appendChild(style)
    },
  }

  try {
    const component = await loadModule('__entry__.vue', options as any)
    if (version !== compileVersion) return
    compiled.value = component
    renderKey.value++
  } catch (e: any) {
    if (version !== compileVersion) return
    console.error('[HomepagePreview] compile error:', e)
    error.value = e?.message || String(e)
  }
}

onMounted(() => {
  doCompile()
  // Rewrite image URLs so /logo.png → /public-files/logo.png etc.
  startUrlRewriter()
  if (props.fullscreen) syncDocumentTheme()
})

// Rewrite img[src] and other asset URLs from root-relative to /public-files/ proxy
let observer: MutationObserver | null = null
function startUrlRewriter() {
  if (!previewRoot.value) return
  observer = new MutationObserver(() => rewriteUrls())
  observer.observe(previewRoot.value, { childList: true, subtree: true, attributes: true, attributeFilter: ['src', 'href'] })
  rewriteUrls()
}

function rewriteUrls() {
  if (!previewRoot.value) return
  // Rewrite img[src], video[src], a[href] that are root-relative (start with / but not /api or /public-files)
  previewRoot.value.querySelectorAll('img[src], video[src]').forEach(el => {
    const src = el.getAttribute('src')
    if (src && src.startsWith('/') && !src.startsWith('/public-files/') && !src.startsWith('/api/')) {
      el.setAttribute('src', '/public-files' + src)
    }
  })
}

// Watch only the files that participate in the homepage preview.
watch(previewFileSignature, () => {
  scheduleCompile()
})

// Also re-compile when the current file is saved (content changes)
watch(() => store.currentFile?.content, () => {
  if (store.currentFile) scheduleCompile()
})

watch(isDark, () => {
  syncDocumentTheme()
})

onUnmounted(() => {
  if (debounceTimer) clearTimeout(debounceTimer)
  observer?.disconnect()
  observer = null
  scopedStyleEl?.remove()
  scopedStyleEl = null
  const styles = document.querySelectorAll('style[data-sfc-preview]')
  styles.forEach(s => s.remove())
})
</script>

<template>
  <div
    ref="previewRoot"
    class="homepage-preview"
    :class="{ dark: isDark, 'homepage-preview--fullscreen': fullscreen }"
  >
    <!-- Simulated VitePress Nav Bar -->
    <nav class="preview-nav">
      <div class="preview-nav-inner">
        <span class="preview-nav-title">{{ siteTitle }}</span>
        <div class="preview-nav-links">
          <a v-for="item in navItems" :key="item.link" class="preview-nav-link">{{ item.text }}</a>
        </div>
        <button type="button" @click="isDark = !isDark" class="preview-theme-toggle" :title="isDark ? '切换亮色' : '切换暗色'">
          <svg v-if="isDark" xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>
          <svg v-else xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>
        </button>
      </div>
    </nav>

    <!-- Preview Content -->
    <component v-if="compiled && !error" :is="compiled" :key="renderKey" />
    <div v-else-if="error" class="preview-error">
      <p class="error-title">预览加载失败</p>
      <p class="error-msg">{{ error }}</p>
    </div>
    <div v-else class="preview-loading">
      <div class="loading-spinner" />
      <p>正在编译预览...</p>
    </div>
  </div>
</template>

<style scoped>
.homepage-preview {
  height: 100%;
  overflow-y: auto;
  background: var(--color-bg, #ffffff);
  color: var(--color-text, #1e293b);
}

.homepage-preview--fullscreen {
  height: auto;
  min-height: 100vh;
  overflow: visible;
  width: 100%;
}

.homepage-inner {
  min-height: 100%;
  width: 100%;
}

/* Nav bar — 对齐 VitePress .VPNav */
.preview-nav {
  position: sticky;
  top: 0;
  z-index: 10;
  height: 64px;
  border-bottom: 1px solid var(--color-border, #e2e8f0);
  background: var(--color-bg, #ffffff);
  backdrop-filter: blur(12px);
}
.preview-nav-inner {
  max-width: calc(var(--vp-layout-max-width, 1440px) - 64px);
  margin: 0 auto;
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 32px;
  gap: 24px;
}
.preview-nav-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text, #1e293b);
  white-space: nowrap;
}
.preview-nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
}
.preview-nav-link {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary, #64748b);
  text-decoration: none;
  padding: 0 12px;
  line-height: 64px;
  border-radius: 0;
  transition: color 0.25s;
  cursor: default;
}
.preview-nav-link:hover {
  color: var(--color-text, #1e293b);
  background: transparent;
}
.preview-theme-toggle {
  margin-left: auto;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  border: none;
  background: transparent;
  color: var(--color-text-secondary, #64748b);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: color 0.25s, background 0.25s;
  flex-shrink: 0;
}
.preview-theme-toggle:hover {
  color: var(--color-text, #1e293b);
  background: var(--color-surface, #f8fafc);
}

.preview-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 40vh;
  color: #94a3b8;
  gap: 12px;
}

.loading-spinner {
  width: 24px;
  height: 24px;
  border: 2px solid #e2e8f0;
  border-top-color: #1d3b9f;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.preview-error {
  padding: 24px;
  margin: 16px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  border-radius: 8px;
  color: #991b1b;
}

.error-title {
  font-weight: 600;
  margin: 0 0 8px;
}

.error-msg {
  font-size: 13px;
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
}

@media (max-width: 768px) {
  .preview-nav-inner {
    padding: 0 16px;
    gap: 12px;
  }
  .preview-nav-links {
    display: none;
  }
}
</style>
