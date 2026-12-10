<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import {
  DialogRoot,
  DialogPortal,
  DialogOverlay,
  DialogContent,
  DialogTitle,
  DialogClose,
} from 'radix-vue'
import { X, Loader, ChevronLeft, ChevronRight, ArrowLeft } from 'lucide-vue-next'
import {
  fetchBuildRecords,
  fetchBuildRecord,
  type BuildRecordSummary,
  type BuildRecordDetail,
} from '@/api/buildRecords'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()

const PAGE_SIZE = 15
const items = ref<BuildRecordSummary[]>([])
const total = ref(0)
const currentPage = ref(1)
const loading = ref(false)

const selected = ref<BuildRecordDetail | null>(null)
const detailLoading = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))
const pageStart = computed(() => (currentPage.value - 1) * PAGE_SIZE + 1)
const pageEnd = computed(() => Math.min(currentPage.value * PAGE_SIZE, total.value))

async function loadPage(page: number) {
  loading.value = true
  try {
    const offset = (page - 1) * PAGE_SIZE
    const res = await fetchBuildRecords(PAGE_SIZE, offset)
    items.value = res.data!.items
    total.value = res.data!.total
    currentPage.value = page
  } finally {
    loading.value = false
  }
}

async function openDetail(id: number) {
  detailLoading.value = true
  selected.value = null
  try {
    selected.value = (await fetchBuildRecord(id)).data!
  } finally {
    detailLoading.value = false
  }
}

function backToList() {
  selected.value = null
}

function goPrev() {
  if (currentPage.value > 1) loadPage(currentPage.value - 1)
}
function goNext() {
  if (currentPage.value < totalPages.value) loadPage(currentPage.value + 1)
}

function statusLabel(s: string) {
  return s === 'SUCCESS' ? '成功' : s === 'FAILED' ? '失败' : '进行中'
}

function formatTime(iso: string | null) {
  if (!iso) return '-'
  return new Date(iso).toLocaleString('zh-CN', {
    month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit', second: '2-digit',
  })
}

function formatDuration(ms: number | null) {
  if (ms == null) return '-'
  if (ms < 1000) return `${ms}ms`
  const s = ms / 1000
  if (s < 60) return `${s.toFixed(1)}s`
  return `${Math.floor(s / 60)}m${Math.round(s % 60)}s`
}

watch(() => props.open, (v) => {
  if (v) {
    selected.value = null
    loadPage(1)
  }
})
</script>

<template>
  <DialogRoot :open="open" @update:open="(v) => { if (!v) emit('close') }">
    <DialogPortal>
      <DialogOverlay class="bh-overlay" />
      <DialogContent class="bh-dialog">
        <header class="bh-header">
          <div class="min-w-0">
            <DialogTitle class="bh-title">{{ selected ? '构建详情' : '构建历史' }}</DialogTitle>
            <p class="bh-sub">{{ selected ? formatTime(selected.startedAt) : `共 ${total} 条，按时间倒序` }}</p>
          </div>
          <div class="bh-actions">
            <button v-if="selected" type="button" class="bh-back-btn" @click="backToList">
              <ArrowLeft :size="15" /><span>返回列表</span>
            </button>
            <DialogClose class="bh-close-btn">
              <X :size="18" />
            </DialogClose>
          </div>
        </header>

        <!-- 详情 -->
        <div v-if="selected" class="bh-body">
          <div class="bh-meta">
            <span class="bh-badge" :class="`bh-badge--${selected.status.toLowerCase()}`">{{ statusLabel(selected.status) }}</span>
            <span class="bh-meta-item">触发人：{{ selected.triggeredBy || '-' }}</span>
            <span class="bh-meta-item">耗时：{{ formatDuration(selected.durationMs) }}</span>
            <span class="bh-meta-item">日志 {{ selected.logLineCount ?? 0 }} 行</span>
          </div>
          <p v-if="selected.errorMessage" class="bh-error">{{ selected.errorMessage }}</p>
          <pre class="bh-log">{{ selected.logText || '（无日志输出）' }}</pre>
        </div>

        <!-- 列表 -->
        <div v-else class="bh-body">
          <div v-if="loading || detailLoading" class="bh-loading">
            <Loader :size="16" class="animate-spin" /> 加载中…
          </div>
          <ul v-else-if="items.length" class="bh-list">
            <li v-for="it in items" :key="it.id">
              <button type="button" class="bh-row" @click="openDetail(it.id)">
                <span class="bh-badge" :class="`bh-badge--${it.status.toLowerCase()}`">{{ statusLabel(it.status) }}</span>
                <span class="bh-row-main">
                  <span class="bh-row-trigger">{{ it.triggeredBy || '系统' }}</span>
                  <span class="bh-row-time">{{ formatTime(it.startedAt) }}</span>
                </span>
                <span class="bh-row-meta">
                  <span>{{ formatDuration(it.durationMs) }}</span>
                  <span>{{ it.logLineCount ?? 0 }} 行</span>
                </span>
              </button>
            </li>
          </ul>
          <p v-else class="bh-empty">暂无构建记录</p>
        </div>

        <footer v-if="!selected && total > 0" class="bh-footer">
          <button type="button" class="bh-page-btn" :disabled="loading || currentPage <= 1" @click="goPrev">
            <ChevronLeft :size="14" /> 上一页
          </button>
          <span class="bh-page-info">
            第 {{ currentPage }} / {{ totalPages }} 页
            <span class="bh-page-range">（{{ pageStart }}–{{ pageEnd }}）</span>
          </span>
          <button type="button" class="bh-page-btn" :disabled="loading || currentPage >= totalPages" @click="goNext">
            下一页 <ChevronRight :size="14" />
          </button>
        </footer>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>

<style scoped>
.bh-overlay {
  position: fixed;
  inset: 0;
  z-index: 50;
  background: rgb(0 0 0 / 30%);
}

.bh-dialog {
  position: fixed;
  z-index: 50;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  width: min(40rem, calc(100vw - 2rem));
  max-height: min(82vh, 42rem);
  background: var(--color-surface);
  border-radius: var(--radius-lg, 0.75rem);
  box-shadow: 0 20px 48px rgb(0 0 0 / 18%);
  outline: none;
}

.bh-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 1rem 1.25rem;
  border-bottom: 1px solid var(--color-border-subtle);
  flex-shrink: 0;
}

.bh-title {
  font-size: 1rem;
  font-weight: 600;
  color: var(--color-text);
}

.bh-sub {
  margin-top: 0.125rem;
  font-size: 0.75rem;
  color: var(--color-text-muted);
}

.bh-actions {
  display: flex;
  align-items: center;
  gap: 0.25rem;
  flex-shrink: 0;
}

.bh-back-btn,
.bh-close-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.375rem 0.5rem;
  font-size: 0.75rem;
  color: var(--color-text-muted);
  border-radius: var(--radius-md);
  cursor: pointer;
}

.bh-back-btn {
  border: 1px solid var(--color-border);
  background: var(--color-surface-alt);
}

.bh-back-btn:hover {
  color: var(--color-primary);
  border-color: rgba(62, 207, 142, 0.35);
  background: var(--color-primary-bg);
}

.bh-close-btn:hover {
  color: var(--color-text);
  background: var(--color-surface-alt);
}

.bh-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0.75rem 1.25rem;
}

.bh-loading,
.bh-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  padding: 3rem 1rem;
  font-size: 0.8125rem;
  color: var(--color-text-muted);
}

.bh-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.5rem;
  font-size: 0.75rem;
  color: var(--color-text-muted);
}

.bh-meta-item {
  white-space: nowrap;
}

.bh-error {
  margin-bottom: 0.5rem;
  padding: 0.5rem 0.625rem;
  font-size: 0.75rem;
  color: #dc2626;
  background: rgba(220, 38, 38, 0.08);
  border-radius: var(--radius-md);
  word-break: break-all;
}

.bh-log {
  margin: 0;
  padding: 0.75rem;
  max-height: 26rem;
  overflow: auto;
  font-family: var(--font-mono, ui-monospace, monospace);
  font-size: 11px;
  line-height: 1.55;
  color: var(--color-text-muted);
  background: var(--color-surface-alt);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  white-space: pre-wrap;
  word-break: break-all;
}

.bh-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

.bh-row {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  width: 100%;
  padding: 0.625rem 0.75rem;
  background: var(--color-surface-alt);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: border-color 0.15s, background 0.15s;
  text-align: left;
}

.bh-row:hover {
  border-color: rgba(62, 207, 142, 0.4);
  background: var(--color-primary-bg);
}

.bh-row-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.125rem;
}

.bh-row-trigger {
  font-size: 0.8125rem;
  font-weight: 500;
  color: var(--color-text);
}

.bh-row-time {
  font-size: 0.6875rem;
  color: var(--color-text-muted);
}

.bh-row-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.125rem;
  font-size: 0.6875rem;
  color: var(--color-text-muted);
  white-space: nowrap;
}

.bh-badge {
  display: inline-flex;
  align-items: center;
  padding: 0.125rem 0.5rem;
  font-size: 0.6875rem;
  font-weight: 600;
  border-radius: 9999px;
  white-space: nowrap;
}

.bh-badge--success {
  color: var(--color-primary-dark, #24b47e);
  background: var(--color-primary-bg, rgba(62, 207, 142, 0.12));
}

.bh-badge--failed {
  color: #dc2626;
  background: rgba(220, 38, 38, 0.1);
}

.bh-badge--running {
  color: #b45309;
  background: rgba(245, 158, 11, 0.12);
}

.bh-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  padding: 0.75rem 1.25rem;
  border-top: 1px solid var(--color-border-subtle);
  flex-shrink: 0;
}

.bh-page-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.25rem;
  padding: 0.4375rem 0.75rem;
  font-size: 0.75rem;
  font-weight: 500;
  color: var(--color-text-muted);
  background: var(--color-surface-alt);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: color 0.15s, border-color 0.15s, background 0.15s;
}

.bh-page-btn:hover:not(:disabled) {
  color: var(--color-primary);
  border-color: rgba(62, 207, 142, 0.35);
  background: var(--color-primary-bg);
}

.bh-page-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.bh-page-info {
  font-size: 0.75rem;
  color: var(--color-text-muted);
  text-align: center;
  white-space: nowrap;
}

.bh-page-range {
  color: var(--color-text-faint);
}
</style>
