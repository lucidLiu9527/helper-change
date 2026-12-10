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
import { X, Loader, ChevronLeft, ChevronRight, Download } from 'lucide-vue-next'
import { toast } from 'vue-sonner'
import type { ActivityItem } from '@/types'
import { fetchActivityLogs, type ActivityLogRecord } from '@/api/activity'
import { useCollaborationStore } from '@/stores/collaboration'
import ActivityLogList from './ActivityLogList.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()

const collab = useCollaborationStore()

const PAGE_SIZE = 20
const items = ref<ActivityItem[]>([])
const total = ref(0)
const currentPage = ref(1)
const loading = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))
const pageStart = computed(() => (currentPage.value - 1) * PAGE_SIZE + 1)
const pageEnd = computed(() => Math.min(currentPage.value * PAGE_SIZE, total.value))

function mapRecord(r: ActivityLogRecord): ActivityItem {
  return {
    id: r.id,
    type: r.type,
    summary: r.summary,
    user: r.userName,
    docId: r.docId ?? undefined,
    docTitle: r.docTitle ?? undefined,
    at: new Date(r.createdAt).getTime(),
  }
}

async function loadPage(page: number) {
  loading.value = true
  try {
    const offset = (page - 1) * PAGE_SIZE
    const res = await fetchActivityLogs(PAGE_SIZE, offset)
    items.value = res.data!.items.map(mapRecord)
    total.value = res.data!.total
    currentPage.value = page
  } finally {
    loading.value = false
  }
}

function goPrev() {
  if (currentPage.value > 1) loadPage(currentPage.value - 1)
}

function goNext() {
  if (currentPage.value < totalPages.value) loadPage(currentPage.value + 1)
}

function exportCollabData() {
  navigator.clipboard.writeText(collab.exportCollaborationData())
  toast.success('协作数据已复制到剪贴板')
}

watch(() => props.open, (v) => {
  if (v) loadPage(1)
})
</script>

<template>
  <DialogRoot :open="open" @update:open="(v) => { if (!v) emit('close') }">
    <DialogPortal>
      <DialogOverlay class="activity-log-overlay" />
      <DialogContent class="activity-log-dialog">
        <header class="activity-log-dialog-header">
          <div class="min-w-0">
            <DialogTitle class="activity-log-dialog-title">活动记录</DialogTitle>
            <p class="activity-log-dialog-sub">共 {{ total }} 条，按时间倒序</p>
          </div>
          <div class="activity-log-dialog-actions">
            <button
              type="button"
              class="activity-log-export-btn"
              title="导出协作数据（JSON）"
              @click="exportCollabData"
            >
              <Download :size="15" />
              <span>导出</span>
            </button>
            <DialogClose class="activity-log-close-btn">
              <X :size="18" />
            </DialogClose>
          </div>
        </header>

        <div class="activity-log-dialog-body">
          <div v-if="loading" class="activity-log-loading">
            <Loader :size="16" class="animate-spin" /> 加载中…
          </div>
          <ActivityLogList v-else-if="items.length" :items="items" detailed />
          <p v-else class="activity-log-empty">暂无活动记录</p>
        </div>

        <footer v-if="total > 0" class="activity-log-dialog-footer">
          <button
            type="button"
            class="activity-log-page-btn"
            :disabled="loading || currentPage <= 1"
            @click="goPrev"
          >
            <ChevronLeft :size="14" />
            上一页
          </button>
          <span class="activity-log-page-info">
            第 {{ currentPage }} / {{ totalPages }} 页
            <span class="activity-log-page-range">（{{ pageStart }}–{{ pageEnd }}）</span>
          </span>
          <button
            type="button"
            class="activity-log-page-btn"
            :disabled="loading || currentPage >= totalPages"
            @click="goNext"
          >
            下一页
            <ChevronRight :size="14" />
          </button>
        </footer>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>

<style scoped>
.activity-log-overlay {
  position: fixed;
  inset: 0;
  z-index: 50;
  background: rgb(0 0 0 / 30%);
}

.activity-log-dialog {
  position: fixed;
  z-index: 50;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  width: min(32rem, calc(100vw - 2rem));
  max-height: min(80vh, 40rem);
  background: var(--color-surface);
  border-radius: var(--radius-lg, 0.75rem);
  box-shadow: 0 20px 48px rgb(0 0 0 / 18%);
  outline: none;
}

.activity-log-dialog-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 1rem 1.25rem;
  border-bottom: 1px solid var(--color-border-subtle);
  flex-shrink: 0;
}

.activity-log-dialog-title {
  font-size: 1rem;
  font-weight: 600;
  color: var(--color-text);
}

.activity-log-dialog-sub {
  margin-top: 0.125rem;
  font-size: 0.75rem;
  color: var(--color-text-muted);
}

.activity-log-dialog-actions {
  display: flex;
  align-items: center;
  gap: 0.25rem;
  flex-shrink: 0;
}

.activity-log-export-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.3125rem;
  padding: 0.375rem 0.625rem;
  font-size: 0.75rem;
  font-weight: 500;
  color: var(--color-text-muted);
  background: var(--color-surface-alt);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: color 0.15s, border-color 0.15s, background 0.15s;
}

.activity-log-export-btn:hover {
  color: var(--color-primary);
  border-color: rgba(62, 207, 142, 0.35);
  background: var(--color-primary-bg);
}

.activity-log-close-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0.375rem;
  color: var(--color-text-muted);
  border-radius: var(--radius-md);
  cursor: pointer;
}

.activity-log-close-btn:hover {
  color: var(--color-text);
  background: var(--color-surface-alt);
}

.activity-log-dialog-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0.75rem 1.25rem;
}

.activity-log-loading,
.activity-log-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  padding: 3rem 1rem;
  font-size: 0.8125rem;
  color: var(--color-text-muted);
}

.activity-log-dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  padding: 0.75rem 1.25rem;
  border-top: 1px solid var(--color-border-subtle);
  flex-shrink: 0;
}

.activity-log-page-btn {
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

.activity-log-page-btn:hover:not(:disabled) {
  color: var(--color-primary);
  border-color: rgba(62, 207, 142, 0.35);
  background: var(--color-primary-bg);
}

.activity-log-page-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.activity-log-page-info {
  font-size: 0.75rem;
  color: var(--color-text-muted);
  text-align: center;
  white-space: nowrap;
}

.activity-log-page-range {
  color: var(--color-text-faint);
}
</style>
