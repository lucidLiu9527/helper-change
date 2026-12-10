<script setup lang="ts">
import { useSitePreview } from '@/composables/useSitePreview'
import { X, ExternalLink } from 'lucide-vue-next'

const { state, startPreview, cancelPreview, openResult } = useSitePreview()
</script>

<template>
  <div v-if="state.open" class="fixed inset-0 z-50 flex items-center justify-center">
    <div class="fixed inset-0 bg-black/30" />
    <div class="relative z-50 bg-surface border border-border rounded-xl shadow-2xl w-full max-w-lg p-6">
      <div class="flex items-center justify-between mb-1">
        <h3 class="text-lg font-semibold">站点预览</h3>
        <button
          @click="cancelPreview"
          class="p-1 text-text-muted hover:text-text rounded cursor-pointer"
          aria-label="关闭站点预览弹窗"
        >
          <X :size="18" />
        </button>
      </div>
      <p class="text-sm text-text-muted mb-4">{{ state.error || state.message || (state.building ? '构建中...' : '构建完成') }}</p>

      <div v-if="state.building">
        <div class="w-full h-2 bg-surface-alt rounded-full overflow-hidden mb-4">
          <div
            class="h-full bg-primary rounded-full transition-all duration-300 ease-out"
            :style="{ width: Math.max(state.progress, 4) + '%' }"
          />
        </div>
        <div class="flex items-center justify-between">
          <span class="text-sm font-medium text-primary">{{ state.progress }}%</span>
          <button
            @click="cancelPreview"
            class="px-4 py-1.5 text-sm text-text-muted border border-border rounded-md hover:bg-surface-alt cursor-pointer transition-colors"
          >
            取消
          </button>
        </div>
      </div>

      <div v-else-if="state.error">
        <div class="flex justify-end gap-3">
          <button
            @click="state.open = false"
            class="px-4 py-1.5 text-sm text-text-muted border border-border rounded-md hover:bg-surface-alt cursor-pointer transition-colors"
          >
            关闭
          </button>
          <button
            @click="startPreview(state.path)"
            class="px-4 py-1.5 text-sm text-white bg-primary hover:bg-primary-dark rounded-md cursor-pointer font-medium"
          >
            重试
          </button>
        </div>
      </div>

      <div v-else>
        <p class="text-xs text-text-muted mb-4 break-all font-mono bg-surface-alt border border-border rounded-md px-3 py-2">{{ state.url }}</p>
        <div class="flex justify-end">
          <button
            @click="openResult"
            class="flex items-center gap-1.5 px-4 py-1.5 text-sm text-white bg-primary hover:bg-primary-dark rounded-md cursor-pointer font-medium"
          >
            <ExternalLink :size="15" />
            打开站点
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
