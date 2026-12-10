import { defineConfig } from 'vitepress'
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const base = '/helper/'
const guidePrefix = '/guide'

function loadEnv() {
  const envPath = path.resolve(__dirname, '..', '..', '.env')
  if (!fs.existsSync(envPath)) return {}
  const content = fs.readFileSync(envPath, 'utf-8')
  const env = {}
  for (const line of content.split('\n')) {
    const trimmed = line.trim()
    if (!trimmed || trimmed.startsWith('#')) continue
    const eqIdx = trimmed.indexOf('=')
    if (eqIdx > 0) env[trimmed.substring(0, eqIdx).trim()] = trimmed.substring(eqIdx + 1).trim()
  }
  return env
}

const env = loadEnv()
const API_BASE = process.env.API_BASE || env.API_BASE || 'http://localhost:8080'

const tokenizeChinese = (text) => {
  return text.replace(/([\u4e00-\u9fa5])/g, ' $1 ').trim().split(/\s+/)
}

async function fetchJson(url) {
  try {
    const res = await fetch(url)
    if (!res.ok) return null
    return res.json()
  } catch {
    return null
  }
}

async function fetchSettings() {
  const defaults = {
    site_title: '帮助文档中心',
    site_description: '开源帮助文档系统，支持在线编辑与静态发布',
    site_icon_svg: '/helper/logo.svg',
    site_icon_png: '/helper/logo.svg',
    site_nav: '[{"text":"首页","link":"/"},{"text":"文档","link":"/guide/quick-start/introduction"}]',
    site_search: 'true',
    site_dark_mode: 'true',
  }
  try {
    const res = await fetchJson(`${API_BASE}/api/settings`)
    if (!res || !Array.isArray(res.data)) return defaults
    const map = {}
    for (const s of res.data) {
      map[s.settingKey] = s.settingValue
    }
    return { ...defaults, ...map }
  } catch {
    return defaults
  }
}

async function generateSidebar() {
  const sidebar = []

  const treeRes = await fetchJson(`${API_BASE}/api/categories/tree-with-docs`)
  if (!treeRes) return buildLocalSidebar()

  const categories = treeRes.data || treeRes
  if (!Array.isArray(categories)) return buildLocalSidebar()

  categories.sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))

  for (const cat of categories) {
    const docs = cat.documents
    if (!Array.isArray(docs) || docs.length === 0) continue

    sidebar.push({
      text: cat.name,
      collapsed: true,
      items: docs.map(d => ({
        text: d.title,
        link: `${guidePrefix}/${cat.code}/${d.slug}`
      }))
    })
  }

  return sidebar
}

/** 后端不可用时的兜底：扫描本地 guide 目录生成侧边栏，保证离线也能完整浏览 */
function buildLocalSidebar() {
  const guideDir = path.resolve(__dirname, '..', 'guide')
  if (!fs.existsSync(guideDir)) return []

  const sidebar = []
  const dirs = fs.readdirSync(guideDir, { withFileTypes: true })
    .filter(e => e.isDirectory())
    .map(e => e.name)
    .sort()

  for (const code of dirs) {
    const catDir = path.join(guideDir, code)
    const items = []
    for (const f of fs.readdirSync(catDir).sort()) {
      if (!f.endsWith('.md')) continue
      const content = fs.readFileSync(path.join(catDir, f), 'utf-8')
      const m = content.match(/^#\s+(.+)\s*$/m)
      items.push({
        text: m ? m[1].trim() : f.replace(/\.md$/, ''),
        link: `${guidePrefix}/${code}/${f.replace(/\.md$/, '')}`
      })
    }
    if (items.length > 0) {
      sidebar.push({
        text: code.split('-').map(s => s.charAt(0).toUpperCase() + s.slice(1)).join(' '),
        collapsed: true,
        items
      })
    }
  }
  return sidebar
}

function parseNav(navStr) {
  try {
    const items = JSON.parse(navStr)
    if (Array.isArray(items)) return items
  } catch {}
  return [{ text: '首页', link: '/' }, { text: '文档', link: `${guidePrefix}/asset/asset` }]
}

const settings = await fetchSettings()
const navItems = parseNav(settings.site_nav)
const searchEnabled = settings.site_search === 'true'
const darkModeEnabled = settings.site_dark_mode !== 'false'

export default defineConfig({
  head: [
    ['link', { rel: 'icon', type: 'image/svg+xml', href: settings.site_icon_svg }],
    ['link', { rel: 'alternate icon', href: settings.site_icon_png }]
  ],
  base,
  vite: {
    server: {
      host: '127.0.0.1',
      port: 5175,
      proxy: {
        '/api': {
          target: API_BASE,
          changeOrigin: true
        }
      }
    }
  },
  title: settings.site_title,
  description: settings.site_description,
  appearance: true,
  themeConfig: {
    nav: navItems,
    search: searchEnabled ? {
      provider: 'local',
      options: {
        miniSearch: { options: { tokenize: tokenizeChinese } }
      }
    } : undefined,
    sidebar: {
      // 仅文档区显示侧边栏；/footer/ 等独立页面（如服务条款）不渲染（参照 Vue 官方文档）
      '/guide/': await generateSidebar()
    },
    markdown: { lazyLoading: true }
  }
})
