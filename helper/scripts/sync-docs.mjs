import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const GUIDE_DIR = path.resolve(__dirname, '..', 'docs', 'guide')

function loadEnv() {
  const envPath = path.resolve(__dirname, '..', '.env')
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

const NETWORK_ERROR_CODES = new Set([
  'ECONNREFUSED', 'ECONNRESET', 'ENOTFOUND', 'ETIMEDOUT',
  'EAI_AGAIN', 'EHOSTUNREACH', 'ENETUNREACH', 'EPIPE'
])

/** 判断是否为网络层错误（后端未启动 / 不可达），而非数据错误 */
function isNetworkError(err) {
  if (!err) return false
  const code = err.code || err.cause?.code
  const name = err.name || err.cause?.name
  return err.message === 'fetch failed'
    || name === 'TimeoutError'
    || (code && NETWORK_ERROR_CODES.has(code))
}

async function fetchJson(url) {
  const res = await fetch(url, { signal: AbortSignal.timeout(5000) })
  if (!res.ok) throw new Error(`请求失败: ${url} (${res.status})`)
  return res.json()
}

async function syncDocuments() {
  console.log(`[sync] 开始同步文档，API: ${API_BASE}`)

  const res = await fetchJson(`${API_BASE}/api/sync/guide`)
  const categories = res.data || res

  if (!Array.isArray(categories)) {
    throw new Error('分类数据格式错误')
  }

  console.log(`[sync] 获取到 ${categories.length} 个分类（仅已发布）`)

  const expectedFiles = new Set()

  for (const cat of categories) {
    const catDir = path.join(GUIDE_DIR, cat.code)
    fs.mkdirSync(catDir, { recursive: true })

    const docs = cat.documents || []
    console.log(`[sync]   分类 [${cat.code}] ${cat.name}: ${docs.length} 个文档`)

    for (const doc of docs) {
      const filePath = path.join(catDir, `${doc.slug}.md`)
      const content = buildMarkdown(doc)
      fs.writeFileSync(filePath, content, 'utf-8')
      expectedFiles.add(path.normalize(filePath))
      console.log(`[sync]      -> ${doc.slug}.md (${doc.title})`)
    }
  }

  cleanOrphanFiles(expectedFiles)
  console.log('[sync] 同步完成')
}

async function syncHomepageDocuments() {
  console.log('[sync] 开始同步首屏文档...')

  const DOCS_DIR = path.resolve(__dirname, '..', 'docs')

  try {
    const res = await fetchJson(`${API_BASE}/api/sync/homepage`)
    const docs = res.data || res

    if (!Array.isArray(docs)) {
      console.log('[sync] 未获取到首屏文档数据，跳过')
      return
    }

    for (const doc of docs) {
      const filePath = path.join(DOCS_DIR, doc.filePath)
      fs.mkdirSync(path.dirname(filePath), { recursive: true })

      let content = ''
      if (doc.frontmatter) {
        content = '---\n' + formatFrontmatterString(doc.frontmatter) + '\n---\n'
      }
      if (doc.content) {
        content += doc.content
      }
      fs.writeFileSync(filePath, content, 'utf-8')
      console.log(`[sync]   首屏文档 -> ${doc.filePath} (${doc.title})`)
    }

    console.log(`[sync] 首屏文档同步完成，共 ${docs.length} 个`)

    writeFooterLinks(docs, DOCS_DIR)
  } catch (err) {
    console.warn('[sync] 首屏文档同步失败（可能后端未启动）:', err.message)
  }
}

/** 按分类（footer/<code>/<slug>.md）聚合首屏文档，生成页脚渲染用的 links.json */
const CATEGORY_LABELS = {
  docs: '文档',
  about: '关于',
  resources: '资源',
  products: '相关产品',
  help: '帮助',
  legal: '协议'
}

function writeFooterLinks(docs, docsDir) {
  const groups = {}
  for (const doc of docs) {
    const fp = (doc.filePath || '').replace(/\\/g, '/')
    const m = fp.match(/^footer\/([^/]+)\/[^/]+\.md$/i)
    const code = m ? m[1] : 'misc'
    const cat = CATEGORY_LABELS[code] || code
    const link = '/' + fp.replace(/\.md$/i, '')
    if (!groups[code]) groups[code] = { label: cat, items: [] }
    groups[code].items.push({ text: doc.title, link })
  }
  const links = Object.entries(groups).map(([code, g]) => ({ text: g.label, code, items: g.items }))
  fs.writeFileSync(path.join(docsDir, 'footer', 'links.json'), JSON.stringify(links, null, 2) + '\n', 'utf-8')
  console.log(`[sync] 页脚链接 -> footer/links.json（${links.length} 个分组）`)
}

function formatFrontmatterString(fm) {
  let obj = fm
  if (typeof fm === 'string') {
    try {
      obj = JSON.parse(fm)
    } catch {
      return fm
    }
  }
  if (typeof obj === 'object' && !Array.isArray(obj)) {
    const lines = []
    for (const [key, value] of Object.entries(obj)) {
      if (Array.isArray(value)) {
        lines.push(`${key}: [${value.join(', ')}]`)
      } else if (typeof value === 'object') {
        lines.push(`${key}: ${JSON.stringify(value)}`)
      } else {
        lines.push(`${key}: ${value}`)
      }
    }
    return lines.join('\n')
  }
  return String(fm)
}

function cleanOrphanFiles(expectedFiles) {
  if (!fs.existsSync(GUIDE_DIR)) return

  const removed = []
  const dirs = fs.readdirSync(GUIDE_DIR, { withFileTypes: true })

  for (const entry of dirs) {
    if (!entry.isDirectory()) continue
    const catDir = path.join(GUIDE_DIR, entry.name)

    const files = fs.readdirSync(catDir, { withFileTypes: true })
    for (const f of files) {
      if (!f.isFile() || !f.name.endsWith('.md')) continue
      const filePath = path.normalize(path.join(catDir, f.name))
      if (!expectedFiles.has(filePath)) {
        fs.unlinkSync(filePath)
        removed.push(filePath)
      }
    }

    const remaining = fs.readdirSync(catDir)
    if (remaining.length === 0) {
      fs.rmdirSync(catDir)
      console.log(`[sync]   删除空目录: ${catDir}`)
    }
  }

  for (const r of removed) {
    console.log(`[sync]   清理孤儿文件: ${r}`)
  }
}

function buildMarkdown(doc) {
  const parts = []

  if (doc.frontmatter) {
    parts.push('---')
    parts.push(...formatFrontmatter(doc.frontmatter))
    parts.push('---')
  }

  if (doc.content) {
    let content = doc.content
    if (doc.frontmatter) {
      const startIdx = content.indexOf('---')
      if (startIdx === 0) {
        const endIdx = content.indexOf('---', 3)
        if (endIdx !== -1) {
          content = content.substring(endIdx + 3).trimStart()
        }
      }
    }
    if (content) {
      parts.push(content)
    }
  }

  return parts.join('\n') + '\n'
}

function formatFrontmatter(fm) {
  let obj = fm
  if (typeof fm === 'string') {
    try {
      obj = JSON.parse(fm)
    } catch {
      return [fm]
    }
  }
  if (typeof obj === 'object' && !Array.isArray(obj)) {
    const lines = []
    for (const [key, value] of Object.entries(obj)) {
      if (Array.isArray(value)) {
        lines.push(`${key}: [${value.join(', ')}]`)
      } else {
        lines.push(`${key}: ${value}`)
      }
    }
    return lines
  }
  return [String(fm)]
}

async function main() {
  let skipped = false
  try {
    await syncDocuments()
  } catch (err) {
    if (!isNetworkError(err)) throw err
    // 后端未启动时降级：跳过同步（含孤儿文件清理），使用本地已有文档继续
    console.warn(`[sync] 后端 API 不可用（${API_BASE}），跳过同步，使用本地已有文档继续`)
    skipped = true
  }
  if (!skipped) {
    await syncHomepageDocuments()
  }
}

main().catch(err => {
  console.error('[sync] 同步失败:', err.message)
  process.exit(1)
})
