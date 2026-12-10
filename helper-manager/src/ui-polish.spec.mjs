import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const read = path => readFileSync(new URL(path, import.meta.url), 'utf8')

const sidebar = read('./components/HomepageSidebar.vue')
const settings = read('./components/HomepageSettingsEditor.vue')
const fileEditor = read('./components/HomepageFileEditor.vue')
const sitePreview = read('./composables/useSitePreview.ts')
const css = read('./assets/main.css')
const router = read('./router/index.ts')
const viteConfig = read('../vite.config.ts')

assert(
  !sidebar.includes('class="sidebar-cat-item" @click='),
  'sidebar category rows should not be clickable divs',
)
assert(
  !sidebar.includes('<div\n            v-for="file in store.files"') &&
    !sidebar.includes('<div\n            v-for="doc in store.documents"'),
  'sidebar document rows should render as semantic controls',
)
assert.match(
  sidebar,
  /<button[\s\S]*class="sidebar-cat-item"[\s\S]*:aria-expanded=/,
  'collapsible sidebar groups should expose aria-expanded',
)
assert.match(
  sidebar,
  /<button[\s\S]*class="sidebar-doc-item"[\s\S]*:aria-pressed=/,
  'sidebar file/doc rows should be focusable buttons with selected state',
)

for (const id of ['site-title', 'site-description', 'site-icon-svg', 'site-icon-png']) {
  assert(
    settings.includes(`for="${id}"`) && settings.includes(`id="${id}"`),
    `settings field ${id} should have a bound label`,
  )
}
assert.match(settings, /role="switch"[\s\S]*:aria-checked="siteSearch"/)
assert.match(settings, /role="switch"[\s\S]*:aria-checked="siteDarkMode"/)
assert.match(settings, /:aria-label="`删除导航项/)
assert(!settings.includes('confirm('), 'public asset deletion should not use native confirm')

assert(!css.includes('https://fonts.googleapis.com'), 'fonts should not depend on Google CSS at runtime')
assert(css.includes('@fontsource/inter/400.css'), 'Inter should be loaded from local fontsource assets')
assert.match(css, /\.app-header-tab[\s\S]*min-height:\s*2\.5rem/)
assert.match(css, /\.theme-toggle[\s\S]*min-width:\s*2\.5rem/)
assert.match(css, /\.editor-toolbar-btn[\s\S]*min-height:\s*2\.5rem/)
assert(css.includes('--color-primary-text'), 'theme should include a darker accessible primary text token')

assert(
  fileEditor.includes('aria-label="打开 AI 助手"') &&
    fileEditor.includes('aria-label="在新页面预览站点"'),
  'icon-only editor actions need stable aria labels',
)
assert(
  fileEditor.includes('startPreview') && fileEditor.includes('Eye'),
  'homepage file editor should open site preview via an eye action',
)

assert(
  sitePreview.includes('runSiteBuild') &&
    sitePreview.includes('SITE_PREVIEW_WINDOW_NAME') &&
    sitePreview.includes('/helper/') &&
    !sitePreview.includes('noopener'),
  'site preview should build then open hosted /helper/ without noopener false-negatives',
)

assert(
  router.includes("const EditorView = () => import('@/views/EditorView.vue')") &&
    router.includes("const LoginView = () => import('@/views/LoginView.vue')") &&
    !router.includes('homepage-preview'),
  'top-level routes should be lazy-loaded and should not include an embedded preview page',
)

assert(
  viteConfig.includes('codeSplitting') &&
    viteConfig.includes("name: 'editor-runtime'") &&
    viteConfig.includes("name: 'preview-runtime'") &&
    !viteConfig.includes("'/helper/'"),
  'build should split heavy runtimes and must not proxy /helper/ into the manager app',
)
