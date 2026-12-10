<script setup lang="ts">
import { ref, onMounted, watch, onUnmounted, nextTick } from 'vue'
import { Editor, rootCtx, defaultValueCtx, editorViewCtx, parserCtx, prosePluginsCtx } from '@milkdown/kit/core'
import { commonmark } from '@milkdown/kit/preset/commonmark'
import { gfm } from '@milkdown/kit/preset/gfm'
import { math } from '@milkdown/plugin-math'
import katex from 'katex'
import 'katex/dist/katex.min.css'
import { replaceAll, getMarkdown } from '@milkdown/kit/utils'
import { Selection, Plugin, PluginKey } from '@milkdown/kit/prose/state'
import { Decoration, DecorationSet } from '@milkdown/kit/prose/view'
import 'prosemirror-view/style/prosemirror.css'
import { uploadAsset, fetchCategoryImages } from '@/api/asset'

const LANGS = ['plain', 'javascript', 'typescript', 'python', 'java', 'cpp', 'go', 'rust', 'sql', 'html', 'css', 'bash', 'json', 'yaml', 'xml', 'markdown']
const langKey = new PluginKey('codeBlockLang')
const autolinkKey = new PluginKey('autolink')
const mathEditKey = new PluginKey('mathEdit')

const props = defineProps<{ content: string; documentId?: number; categoryCode?: string }>()
const emit = defineEmits<{
  (e: 'update:content', value: string): void
  (e: 'focus'): void
  (e: 'pendingImageChange', count: number): void
}>()
const mountRef = ref<HTMLDivElement>()
const pasteInputRef = ref<HTMLInputElement>()
const pendingImageFile = ref<File | null>(null)
const pendingImageName = ref('')
const existingImages = ref<string[]>([])
const nameDuplicate = ref(false)
let editor: Editor | undefined
let fromOutside = false
let fromMilkdown = false
let syncTimer: ReturnType<typeof requestAnimationFrame> | null = null
let externalSyncTimer: ReturnType<typeof setTimeout> | null = null
const pendingUploads = new Map<string, { file: File; fileName: string }>()

function currentMarkdown() {
  if (!editor) return ''
  return cleanTableBr(editor.action(getMarkdown()) || '')
}

function applyExternalContent(val: string, immediate = false) {
  if (!editor) return
  if (fromMilkdown) {
    fromMilkdown = false
    return
  }

  const run = () => {
    if (!editor) return
    if (currentMarkdown() === cleanTableBr(val)) return
    fromOutside = true
    editor.action(replaceAll(val))
    nextTick(() => { fromOutside = false })
  }

  if (immediate) {
    if (externalSyncTimer) clearTimeout(externalSyncTimer)
    externalSyncTimer = null
    run()
  } else {
    if (externalSyncTimer) clearTimeout(externalSyncTimer)
    externalSyncTimer = setTimeout(run, 150)
  }
}

function scheduleSync() {
  if (fromOutside) return
  fromMilkdown = true
  if (syncTimer) cancelAnimationFrame(syncTimer)
  syncTimer = requestAnimationFrame(() => {
    syncTimer = null
    if (editor) {
      let md = editor.action(getMarkdown()) || ''
      md = cleanTableBr(md)
      emit('update:content', md)
    }
  })
}

onMounted(async () => {
  if (!mountRef.value) return
  editor = await Editor.make()
    .config(ctx => {
      ctx.set(rootCtx, mountRef.value!)
      ctx.set(defaultValueCtx, props.content)
      ctx.update(prosePluginsCtx, ps => [...ps, createLangPlugin(), createAutolinkPlugin(), createMathEditPlugin(), createSyncPlugin()])
    })
    .use(commonmark)
    .use(gfm)
    .use(math)
    .create()

  const view = editor.ctx.get(editorViewCtx)
  view.dom.addEventListener('input', scheduleSync)
  view.dom.addEventListener('paste', (e: ClipboardEvent) => {
    const files = e.clipboardData?.files
    if (files && files.length > 0) {
      const imageFile = Array.from(files).find(f => f.type.startsWith('image/'))
      if (imageFile && props.documentId) {
        e.preventDefault()
        pendingImageFile.value = imageFile
        pendingImageName.value = ''
        nameDuplicate.value = false
        fetchExistingImages()
        nextTick(() => pasteInputRef.value?.focus())
        return
      }
    }
    setTimeout(scheduleSync, 0)
  })
  view.dom.addEventListener('focusin', () => emit('focus'))
})

watch(() => props.documentId, (id, prev) => {
  if (id !== prev && id != null) {
    pendingUploads.clear()
    applyExternalContent(props.content, true)
  }
})

watch(() => props.content, (val) => {
  applyExternalContent(val, false)
})

onUnmounted(() => {
  if (externalSyncTimer) clearTimeout(externalSyncTimer)
  editor?.destroy()
})

function getView() {
  if (!editor) return null
  return editor.ctx.get(editorViewCtx)
}

function parseMarkdown(md: string) {
  if (!editor) return null
  const parse = editor.ctx.get(parserCtx)
  return parse(md)
}

function cleanTableBr(md: string): string {
  return md.split('\n').map(line =>
    line.includes('|') ? line.replace(/<br\s*\/?>/gi, ' ') : line
  ).join('\n')
}

function createLangPlugin() {
  return new Plugin({
    key: langKey,
    props: {
      handleClick(view, pos, event) {
        const target = event.target as HTMLElement
        const pre = target.closest('pre[data-language]')
        if (!pre) return false
        const rect = pre.getBoundingClientRect()
        const labelH = 24, labelW = 80
        const inLabel = event.clientY - rect.top < labelH && rect.right - event.clientX < labelW
        if (!inLabel) return false
        event.preventDefault()
        const $pos = view.state.doc.resolve(pos)
        for (let d = $pos.depth; d > 0; d--) {
          const node = $pos.node(d)
          if (node.type.name === 'code_block') {
            openLangSelector($pos.before(d), node.attrs.language || '')
            return true
          }
        }
        return false
      }
    }
  })
}

function createSyncPlugin() {
  return new Plugin({
    key: new PluginKey('syncPlugin'),
    view() {
      return {
        update(view, prevState) {
          if (view.state.doc.eq(prevState.doc)) return
          scheduleSync()
        }
      }
    }
  })
}

function createAutolinkPlugin() {
  return new Plugin({
    key: autolinkKey,
    state: {
      init: (_: any, state: any) => buildAutolinkDecos(state.doc),
      apply: (tr: any, old: any) => tr.docChanged ? buildAutolinkDecos(tr.doc) : old
    },
    props: {
      decorations(state: any) { return autolinkKey.getState(state) },
      handleClick(view, _pos, event) {
        if (!(event.ctrlKey || event.metaKey)) return false
        const target = event.target as HTMLElement
        const anchor = target.closest('a')
        if (anchor && anchor.href) {
          event.preventDefault()
          window.open(anchor.href, '_blank')
          return true
        }
        const autolink = target.closest('.autolink') as HTMLElement | null
        if (autolink) {
          event.preventDefault()
          const url = autolink.getAttribute('data-url')
          if (url) window.open(url, '_blank')
          return true
        }
        return false
      },
      handlePaste(view, event) {
        const text = event.clipboardData?.getData('text/plain')
        if (!text) return false
        if (!/\[[^\]]+\]\([^)]+\)/.test(text)) return false

        const doc = parseMarkdown(text)
        if (!doc) return false

        const { from, to } = view.state.selection
        const tr = view.state.tr.replaceWith(from, to, doc.content)
        tr.setSelection(Selection.near(tr.doc.resolve(from + doc.content.size)))
        view.dispatch(tr)
        syncToMarkdown()
        return true
      },
      handleTextInput(view, from, to, text) {
        if (text !== ')') return false

        const $pos = view.state.doc.resolve(from)
        const textBefore = $pos.parent.textContent.slice(0, $pos.parentOffset)
        const match = textBefore.match(/\[([^\]]+)\]\(([^)]*)$/)
        if (!match) return false

        const [, linkText, url] = match as [string, string, string]
        const patternStart = from - match[0].length
        const linkMark = view.state.schema.marks.link
        if (!linkMark) return false

        view.dispatch(
          view.state.tr.replaceWith(
            patternStart, to,
            view.state.schema.text(linkText, [linkMark.create({ href: url })])
          )
        )
        syncToMarkdown()
        return true
      }
    }
  })
}

function createMathEditPlugin() {
  return new Plugin({
    key: mathEditKey,
    props: {
      handleClick(view, pos, event) {
        const target = event.target as HTMLElement
        const mathEl = target.closest('[data-type="math_block"], [data-type="math_inline"]') as HTMLElement | null
        if (!mathEl) return false
        const dataType = mathEl.getAttribute('data-type')!
        event.preventDefault()

        const $pos = view.state.doc.resolve(pos)

        if (dataType === 'math_block') {
          for (let d = $pos.depth; d >= 1; d--) {
            const node = $pos.node(d)
            if (node.type.name === 'math_block') {
              openMathEditor($pos.before(d), node.attrs.value || '', 'math_block')
              return true
            }
          }
          const after = $pos.nodeAfter
          if (after?.type.name === 'math_block') {
            openMathEditor(pos, after.attrs.value || '', 'math_block')
            return true
          }
          const before = $pos.nodeBefore
          if (before?.type.name === 'math_block') {
            openMathEditor(pos - before.nodeSize, before.attrs.value || '', 'math_block')
            return true
          }
        } else {
          const parent = $pos.parent
          const parentStart = $pos.start()
          let foundPos = -1
          let foundValue = ''
          parent.forEach((child: any, offset: number) => {
            if (foundPos >= 0) return
            if (child.type.name === 'math_inline') {
              const childPos = parentStart + offset
              try {
                const dom = view.nodeDOM(childPos)
                if (dom && (dom === mathEl || (dom as HTMLElement).contains(mathEl))) {
                  foundPos = childPos
                  foundValue = child.textContent || ''
                }
              } catch {}
            }
          })
          if (foundPos >= 0) {
            openMathEditor(foundPos, foundValue, 'math_inline')
            return true
          }
        }
        return false
      }
    }
  })
}

function openMathEditor(nodePos: number, currentValue: string, nodeType: string) {
  const view = getView()
  if (!view || !mountRef.value) return
  closeMathEditor()

  const panel = document.createElement('div')
  panel.className = 'math-edit-panel'
  panel.addEventListener('mousedown', (e) => e.preventDefault())

  const header = document.createElement('div')
  header.className = 'math-edit-header'
  header.textContent = nodeType === 'math_block' ? '编辑公式块' : '编辑行内公式'

  const textarea = document.createElement('textarea')
  textarea.className = 'math-edit-textarea'
  textarea.value = currentValue
  textarea.placeholder = '输入 LaTeX，如 E=mc^2'

  const preview = document.createElement('div')
  preview.className = 'math-edit-preview'

  function renderPreview(val: string) {
    preview.innerHTML = ''
    if (!val) return
    try {
      katex.render(val, preview, { throwOnError: false, displayMode: nodeType === 'math_block' })
    } catch {
      preview.textContent = val
    }
  }
  renderPreview(currentValue)
  textarea.addEventListener('input', () => renderPreview(textarea.value))

  const actions = document.createElement('div')
  actions.className = 'math-edit-actions'

  const cancelBtn = document.createElement('button')
  cancelBtn.textContent = '取消'
  cancelBtn.className = 'math-edit-btn cancel'
  cancelBtn.addEventListener('click', () => panel.remove())

  const confirmBtn = document.createElement('button')
  confirmBtn.textContent = '确定'
  confirmBtn.className = 'math-edit-btn confirm'
  confirmBtn.addEventListener('click', () => {
    const newValue = textarea.value
    const node = view.state.doc.nodeAt(nodePos)
    if (!node) { panel.remove(); return }
    const tr = view.state.tr
    if (nodeType === 'math_block') {
      tr.setNodeMarkup(nodePos, undefined, { ...node.attrs, value: newValue })
    } else {
      const schema = view.state.schema
      const newNode = node.type.create(null, newValue ? schema.text(newValue) : null)
      tr.replaceWith(nodePos, nodePos + node.nodeSize, newNode)
    }
    view.dispatch(tr)
    syncToMarkdown()
    panel.remove()
  })

  actions.appendChild(cancelBtn)
  actions.appendChild(confirmBtn)
  panel.appendChild(header)
  panel.appendChild(textarea)
  panel.appendChild(preview)
  panel.appendChild(actions)
  mountRef.value.appendChild(panel)

  try {
    const coords = view.coordsAtPos(nodePos)
    const containerRect = mountRef.value.getBoundingClientRect()
    panel.style.top = (coords.bottom - containerRect.top + mountRef.value.scrollTop + 8) + 'px'
    panel.style.left = Math.max(16, coords.left - containerRect.left) + 'px'
  } catch {
    panel.style.top = '50%'
    panel.style.left = '50%'
    panel.style.transform = 'translate(-50%, -50%)'
  }
  setTimeout(() => textarea.focus(), 50)

  const close = (e: MouseEvent) => {
    if (!panel.contains(e.target as Node)) {
      panel.remove()
      document.removeEventListener('mousedown', close)
    }
  }
  setTimeout(() => document.addEventListener('mousedown', close), 50)
}

function closeMathEditor() {
  mountRef.value?.querySelectorAll('.math-edit-panel').forEach(el => el.remove())
}

function buildAutolinkDecos(doc: any): DecorationSet {
  const decos: Decoration[] = []
  const urlRegex = /https?:\/\/[^\s<>\[\]"'`]+/g
  doc.descendants((node: any, pos: number) => {
    if (node.type.name === 'fence' || node.type.name === 'code_block') return false
    if (!node.isText) return
    if (node.marks?.some((m: any) => m.type.name === 'link' || m.type.name === 'code')) return
    const text = node.text || ''
    let match
    urlRegex.lastIndex = 0
    while ((match = urlRegex.exec(text)) !== null) {
      let url = match[0].replace(/[.,;:!?)}\]]+$/, '')
      const from = pos + match.index
      const to = from + url.length
      decos.push(Decoration.inline(from, to, {
        class: 'autolink',
        'data-url': url,
        title: url
      }))
    }
  })
  return DecorationSet.create(doc, decos)
}

function openLangSelector(nodePos: number, currentLang: string) {
  const view = getView()
  if (!view || !mountRef.value) return
  closeLangSelector()

  const dropdown = document.createElement('div')
  dropdown.className = 'lang-dropdown'

  LANGS.forEach(lang => {
    const item = document.createElement('div')
    item.className = 'lang-dropdown-item' + (lang === (currentLang || 'plain') ? ' active' : '')
    item.textContent = lang
    item.addEventListener('mousedown', (e) => {
      e.preventDefault()
      e.stopPropagation()
      const node = view.state.doc.nodeAt(nodePos)
      if (!node) return
      view.dispatch(view.state.tr.setNodeMarkup(nodePos, undefined, {
        ...node.attrs,
        language: lang === 'plain' ? '' : lang
      }))
      syncToMarkdown()
      dropdown.remove()
    })
    dropdown.appendChild(item)
  })

  mountRef.value.style.position = 'relative'
  mountRef.value.appendChild(dropdown)

  try {
    const coords = view.coordsAtPos(nodePos)
    const rect = mountRef.value.getBoundingClientRect()
    dropdown.style.top = (coords.top - rect.top + mountRef.value.scrollTop + 24) + 'px'
    dropdown.style.right = '16px'
  } catch {
    dropdown.style.top = '0'
    dropdown.style.right = '16px'
  }

  const close = (e: MouseEvent) => {
    if (!dropdown.contains(e.target as Node)) {
      dropdown.remove()
      document.removeEventListener('mousedown', close)
    }
  }
  setTimeout(() => document.addEventListener('mousedown', close), 10)
}

function closeLangSelector() {
  mountRef.value?.querySelectorAll('.lang-dropdown').forEach(el => el.remove())
}

function toggleMark(markName: string) {
  const view = getView()
  if (!view) return
  const mark = view.state.schema.marks[markName]
  if (!mark) return
  const { from, to } = view.state.selection
  const tr = view.state.tr
  if (from === to) {
    const placeholder = '\u200B'
    tr.insertText(placeholder, from)
    tr.addMark(from, from + placeholder.length, mark.create())
    tr.setSelection(Selection.near(tr.doc.resolve(from + placeholder.length)))
  } else if (view.state.doc.rangeHasMark(from, to, mark)) {
    tr.removeMark(from, to, mark)
  } else {
    tr.addMark(from, to, mark.create())
  }
  view.dispatch(tr)
  view.dom.focus()
  syncToMarkdown()
}

const WRAP_TO_MARK: Record<string, string> = { '**': 'strong', '*': 'emphasis', '_': 'emphasis', '`': 'inlineCode' }

function wrapSelection(before: string, after: string) {
  const markName = WRAP_TO_MARK[before]
  if (markName && before === after) {
    toggleMark(markName)
    return
  }
  const view = getView()
  if (!view) return
  const { from, to } = view.state.selection
  let text = view.state.doc.textBetween(from, to)
  if (text.startsWith(before) && text.endsWith(after)) {
    text = text.slice(before.length, after ? -after.length : undefined)
    view.dispatch(view.state.tr.replaceWith(from, to, view.state.schema.text(text)))
  } else if (from === to) {
    view.dispatch(view.state.tr.insertText(before + after, from))
  } else {
    view.dispatch(view.state.tr.replaceWith(from, to, view.state.schema.text(before + text + after)))
  }
  view.dom.focus()
  syncToMarkdown()
}

function setHeadingAtCursor(level: number | null) {
  const view = getView()
  if (!view) return
  const { $from } = view.state.selection
  if (!$from.parent.isTextblock) return

  const node = $from.parent
  const pos = $from.before()
  const textStart = $from.start()
  const textEnd = $from.end()
  let text = node.textContent
  text = text.replace(/^#{1,6}\s*/, '')

  const tr = view.state.tr
  if (text !== node.textContent) tr.insertText(text, textStart, textEnd)

  if (!level) {
    const pType = view.state.schema.nodes['paragraph']
    if (node.type.name !== 'paragraph' && pType) tr.setNodeMarkup(pos, pType)
  } else {
    const hType = view.state.schema.nodes['heading']
    if (hType) tr.setNodeMarkup(pos, node.type.name === 'heading' ? undefined : hType, { level })
  }

  view.dispatch(tr)
  view.dom.focus()
  syncToMarkdown()
}

function insertParsedMarkdown(md: string) {
  const view = getView()
  if (!view) return
  const doc = parseMarkdown(md)
  if (!doc) return
  const { from } = view.state.selection
  let tr = view.state.tr
  let pos = from
  doc.content.forEach(node => {
    tr = tr.insert(pos, node)
    pos += node.nodeSize
  })
  tr.setSelection(Selection.near(tr.doc.resolve(pos)))
  view.dispatch(tr)
  view.dom.focus()
  syncToMarkdown()
}

function insertHr() { insertParsedMarkdown('<br />\n\n---\n\n<br />') }

function insertTable(rows: number, cols: number) {
  const header = '| ' + Array.from({ length: cols }, (_, i) => `列${i + 1}`).join(' | ') + ' |'
  const separator = '| ' + Array(cols).fill('---').join(' | ') + ' |'
  const body = Array.from({ length: Math.max(rows - 1, 0) }, () =>
    '| ' + Array(cols).fill(' ').join(' | ') + ' |'
  )
  insertParsedMarkdown('<br />\n\n' + [header, separator, ...body].join('\n') + '\n\n<br />')
}

function insertCodeBlock(lang?: string) {
  insertParsedMarkdown('<br />\n\n```' + (lang || '') + '\n\n```\n\n<br />')
}

function insertImage(src: string, alt?: string) {
  insertParsedMarkdown(`![${alt || ''}](${src})`)
}

function insertFormula() { insertParsedMarkdown('<br />\n\n$$\n\n$$\n\n<br />') }

function insertLink(text: string, url: string) {
  insertParsedMarkdown(`[${text}](${url})`)
}

function syncToMarkdown() {
  if (!editor) return
  fromMilkdown = true
  nextTick(() => {
    if (editor) {
      let md = editor.action(getMarkdown()) || ''
      md = cleanTableBr(md)
      emit('update:content', md)
    }
  })
}

function notifyPending() {
  emit('pendingImageChange', pendingUploads.size)
}

function cacheAndInsertImage(file: File, fileName?: string) {
  const blobUrl = URL.createObjectURL(file)
  const name = fileName || file.name
  pendingUploads.set(blobUrl, { file, fileName: name })
  insertParsedMarkdown(`![${name}](${blobUrl})`)
  notifyPending()
}

async function uploadOne(blobUrl: string, item: { file: File; fileName: string }): Promise<string | null> {
  const docId = props.documentId
  if (!docId) return null
  const formData = new FormData()
  formData.append('file', item.file)
  formData.append('fileName', item.fileName)
  try {
    const json = await uploadAsset(docId, formData)
    if (json.code === 200 && json.data?.url) {
      URL.revokeObjectURL(blobUrl)
      return json.data.url
    }
  } catch {}
  return null
}

async function flushPendingUploads(): Promise<string> {
  if (pendingUploads.size === 0) return props.content
  let md = props.content
  const entries = Array.from(pendingUploads.entries())
  const results = await Promise.all(
    entries.map(async ([blobUrl, item]) => {
      const serverUrl = await uploadOne(blobUrl, item)
      return { blobUrl, serverUrl }
    })
  )
  for (const { blobUrl, serverUrl } of results) {
    if (serverUrl) {
      md = md.split(blobUrl).join(serverUrl)
    }
    pendingUploads.delete(blobUrl)
  }
  notifyPending()
  return md
}

function hasPendingUploads(): boolean {
  return pendingUploads.size > 0
}

function checkNameDuplicate() {
  const file = pendingImageFile.value
  if (!file || !pendingImageName.value.trim()) { nameDuplicate.value = false; return }
  const ext = file.name.lastIndexOf('.') > 0 ? file.name.substring(file.name.lastIndexOf('.')) : '.png'
  const fullName = pendingImageName.value.trim() + ext
  nameDuplicate.value = existingImages.value.includes(fullName)
}

async function fetchExistingImages() {
  if (!props.categoryCode) { existingImages.value = []; return }
  try {
    const json = await fetchCategoryImages(props.categoryCode)
    if (json.code === 200) existingImages.value = json.data
  } catch { existingImages.value = [] }
}

function confirmPasteUpload() {
  const file = pendingImageFile.value
  if (!file || nameDuplicate.value) return
  const name = pendingImageName.value.trim() || undefined
  pendingImageFile.value = null
  pendingImageName.value = ''
  existingImages.value = []
  nameDuplicate.value = false
  cacheAndInsertImage(file, name)
}

function cancelPasteUpload() {
  pendingImageFile.value = null
  pendingImageName.value = ''
  existingImages.value = []
  nameDuplicate.value = false
}

defineExpose({ toggleMark, wrapSelection, setHeadingAtCursor, insertHr, insertTable, insertCodeBlock, insertImage, insertFormula, insertLink, flushPendingUploads, hasPendingUploads })
</script>

<template>
  <div ref="mountRef" class="milkdown-editor">
    <div v-if="pendingImageFile" class="paste-filename-dialog" @mousedown.prevent @click.stop>
      <div class="paste-filename-body" @mousedown.prevent.stop>
        <div class="paste-filename-title">粘贴图片 — 指定文件名</div>
        <input
          ref="pasteInputRef"
          v-model="pendingImageName"
          class="paste-filename-input"
          :class="{ 'name-error': nameDuplicate }"
          placeholder="输入文件名（不含扩展名），留空则自动生成"
          @input="checkNameDuplicate"
          @keydown.enter.stop="confirmPasteUpload"
          @keydown.escape.stop="cancelPasteUpload"
          @mousedown.stop
        />
        <div v-if="nameDuplicate" class="paste-filename-warning">文件名已存在，请更换</div>
        <div v-if="existingImages.length > 0" class="paste-filename-list">
          <div class="paste-filename-list-title">当前分类已有图片 ({{ existingImages.length }})</div>
          <div class="paste-filename-list-items">
            <span v-for="img in existingImages.slice(0, 20)" :key="img" class="paste-filename-tag">{{ img }}</span>
            <span v-if="existingImages.length > 20" class="paste-filename-tag more">+{{ existingImages.length - 20 }} 更多</span>
          </div>
        </div>
        <div class="paste-filename-actions">
          <button class="paste-filename-btn cancel" @mousedown.prevent.stop="cancelPasteUpload">取消</button>
          <button class="paste-filename-btn confirm" :class="{ disabled: nameDuplicate }" :disabled="nameDuplicate" @mousedown.prevent.stop="confirmPasteUpload">确认</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style>
.milkdown-editor {
  height: 100%;
  overflow-y: auto;
  position: relative;
}
.milkdown-editor .ProseMirror {
  padding: 1.5rem 2rem;
  max-width: 820px;
  margin: 0 auto;
  outline: none;
  min-height: calc(100% - 1px);
  line-height: 1.75;
}
.milkdown-editor h1 { font-size: 1.75rem; font-weight: 700; margin: 1.5rem 0 0.75rem; }
.milkdown-editor h2 { font-size: 1.35rem; font-weight: 600; margin: 1.25rem 0 0.5rem; border-bottom: 1px solid #e2e0ec; padding-bottom: 0.25rem; }
.milkdown-editor h3 { font-size: 1.15rem; font-weight: 600; margin: 1rem 0 0.5rem; }
.milkdown-editor table { border-collapse: collapse; width: 100%; }
.milkdown-editor th, .milkdown-editor td { border: 1px solid #e2e0ec; padding: 0.5rem 0.75rem; }
.milkdown-editor th { background: #f5f3ff; }
.milkdown-editor blockquote { border-left: 3px solid #7c3aed; padding-left: 1rem; color: #6b6680; }
.milkdown-editor pre { background: #1e1b2e; color: #e2e0ec; padding: 1rem; border-radius: 10px; position: relative; overflow: visible; }
.milkdown-editor pre[data-language]:not([data-language=""])::after {
  content: attr(data-language);
  position: absolute;
  top: 0;
  right: 0;
  font-size: 0.68rem;
  color: rgba(255, 255, 255, 0.5);
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  cursor: pointer;
  user-select: none;
  padding: 0.3rem 0.65rem;
  border-radius: 0 10px 0 6px;
  transition: all 0.15s;
  z-index: 1;
  background: rgba(255, 255, 255, 0.06);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.milkdown-editor pre[data-language]:not([data-language=""])::after:hover {
  color: rgba(255, 255, 255, 0.85);
  background: rgba(255, 255, 255, 0.12);
}
.milkdown-editor code { background: #f5f3ff; padding: 2px 6px; border-radius: 4px; font-size: 0.875em; color: #7c3aed; }
.milkdown-editor pre code { background: none; color: inherit; padding: 0; }
.milkdown-editor img { max-width: 100%; border-radius: 10px; }
.milkdown-editor a {
  color: #7c3aed;
  text-decoration: underline;
  text-decoration-color: rgba(124, 58, 237, 0.4);
  cursor: pointer;
  transition: color 0.15s;
}
.milkdown-editor a:hover {
  color: #6d28d9;
  text-decoration-color: #6d28d9;
}

.milkdown-editor .autolink {
  color: #7c3aed;
  text-decoration: underline;
  text-decoration-color: rgba(124, 58, 237, 0.4);
  cursor: pointer;
  transition: color 0.15s;
}
.milkdown-editor .autolink:hover {
  color: #6d28d9;
  text-decoration-color: #6d28d9;
}

.milkdown-editor div[data-type="math_block"] {
  margin: 0.75rem 0;
  padding: 1rem 1.25rem;
  background: #f5f3ff;
  border-radius: 10px;
  border: 1px solid #e2e0ec;
  text-align: center;
  overflow-x: auto;
  min-height: 2.5rem;
  display: flex;
  align-items: center;
  justify-content: center;
}
.milkdown-editor div[data-type="math_block"] .katex-display {
  margin: 0;
}
.milkdown-editor div[data-type="math_block"][data-value=""]::after {
  content: '输入公式...';
  color: #a09cb8;
  font-style: italic;
  font-size: 0.875rem;
}
.milkdown-editor span[data-type="math_inline"] {
  background: #f5f3ff;
  padding: 2px 6px;
  border-radius: 4px;
}

.lang-dropdown {
  position: absolute;
  background: #1e1b2e;
  border: 1px solid #3d3a50;
  border-radius: 8px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.4);
  padding: 4px 0;
  z-index: 200;
  max-height: 240px;
  overflow-y: auto;
  min-width: 130px;
}
.lang-dropdown-item {
  padding: 6px 14px;
  font-size: 0.8rem;
  cursor: pointer;
  color: #e2e0ec;
  transition: background 0.1s;
}
.lang-dropdown-item:hover { background: rgba(124, 58, 237, 0.25); }
.lang-dropdown-item.active { color: #a78bfa; font-weight: 600; }

.math-edit-panel {
  position: absolute;
  z-index: 300;
  background: var(--color-surface, #141414);
  border: 1px solid var(--color-border, #2e2e2e);
  border-radius: 12px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
  padding: 16px;
  min-width: 320px;
  max-width: 500px;
}
.math-edit-header {
  font-size: 0.8rem;
  color: var(--color-text-muted, #898989);
  margin-bottom: 10px;
  font-weight: 500;
}
.math-edit-textarea {
  width: 100%;
  min-height: 60px;
  resize: vertical;
  border: 1px solid var(--color-border, #2e2e2e);
  border-radius: 8px;
  padding: 8px 12px;
  font-family: var(--font-mono, ui-monospace, monospace);
  font-size: 0.85rem;
  outline: none;
  background: var(--color-surface-alt, #171717);
  color: var(--color-text, #fafafa);
  line-height: 1.5;
  box-sizing: border-box;
}
.math-edit-textarea:focus {
  border-color: var(--color-primary, #3ecf8e);
}
.math-edit-preview {
  margin-top: 10px;
  padding: 12px;
  background: var(--color-bg, #0f0f0f);
  border-radius: 8px;
  min-height: 32px;
  text-align: center;
  display: flex;
  align-items: center;
  justify-content: center;
}
.math-edit-preview:empty::after {
  content: '预览区域';
  color: var(--color-text-faint, #b4b4b4);
  font-size: 0.8rem;
}
.math-edit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 12px;
}
.math-edit-btn {
  padding: 6px 16px;
  border-radius: 6px;
  font-size: 0.8rem;
  cursor: pointer;
  border: none;
  transition: all 0.15s;
}
.math-edit-btn.cancel {
  background: var(--color-surface-alt, #171717);
  color: var(--color-text-muted, #898989);
}
.math-edit-btn.cancel:hover {
  background: var(--color-border, #2e2e2e);
}
.math-edit-btn.confirm {
  background: var(--color-primary, #3ecf8e);
  color: #171717;
}
.math-edit-btn.confirm:hover {
  background: var(--color-primary-dark, #24b47e);
  color: #fafafa;
}

.paste-filename-dialog {
  position: absolute;
  inset: 0;
  z-index: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.6);
}
.paste-filename-body {
  background: var(--color-surface, #141414);
  border: 1px solid var(--color-border, #2e2e2e);
  border-radius: 12px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
  padding: 16px 20px;
  min-width: 300px;
  max-width: 420px;
  position: relative;
  z-index: 501;
}
.paste-filename-title {
  font-size: 0.85rem;
  font-weight: 500;
  margin-bottom: 10px;
  color: var(--color-text, #fafafa);
}
.paste-filename-input {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid var(--color-border, #2e2e2e);
  border-radius: 8px;
  padding: 8px 12px;
  font-size: 0.85rem;
  outline: none;
  background: var(--color-surface-alt, #171717);
  color: var(--color-text, #fafafa);
  margin-bottom: 12px;
  position: relative;
  z-index: 502;
}
.paste-filename-input:focus {
  border-color: var(--color-primary, #3ecf8e);
}
.paste-filename-input.name-error {
  border-color: #ef4444;
  background: rgba(239, 68, 68, 0.08);
}
.paste-filename-warning {
  font-size: 0.75rem;
  color: #ef4444;
  margin-top: -6px;
  margin-bottom: 8px;
}
.paste-filename-list {
  margin-bottom: 12px;
}
.paste-filename-list-title {
  font-size: 0.72rem;
  color: var(--color-text-faint, #b4b4b4);
  margin-bottom: 6px;
}
.paste-filename-list-items {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  max-height: 80px;
  overflow-y: auto;
}
.paste-filename-tag {
  font-size: 0.7rem;
  padding: 2px 8px;
  border-radius: 4px;
  background: var(--color-surface-alt, #171717);
  color: var(--color-text-muted, #898989);
  white-space: nowrap;
}
.paste-filename-tag.more {
  background: var(--color-border, #2e2e2e);
  color: var(--color-text-faint, #b4b4b4);
}
.paste-filename-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
.paste-filename-btn {
  padding: 6px 16px;
  border-radius: 6px;
  font-size: 0.8rem;
  cursor: pointer;
  border: none;
  transition: all 0.15s;
}
.paste-filename-btn.cancel {
  background: var(--color-surface-alt, #171717);
  color: var(--color-text-muted, #898989);
}
.paste-filename-btn.cancel:hover {
  background: var(--color-border, #2e2e2e);
}
.paste-filename-btn.confirm {
  background: var(--color-primary, #3ecf8e);
  color: #171717;
}
.paste-filename-btn.confirm:hover {
  background: var(--color-primary-dark, #24b47e);
  color: #fafafa;
}
</style>
