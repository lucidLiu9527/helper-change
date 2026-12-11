<script setup lang="ts">
import { useSitePreview } from '@/composables/useSitePreview'
import { X, ExternalLink, Power } from 'lucide-vue-next'

const { state, startPreview, cancelPreview, openResult, setPreviewEnabled } = useSitePreview()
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

        <!-- 预览服务开关：关闭后 /helper/** 不可访问，降低运行负担 -->
        <div class="flex items-center justify-between mb-4 px-3 py-2 border border-border rounded-md">
          <div class="flex items-center gap-2 text-sm">
            <Power :size="14" :class="state.enabled ? 'text-primary' : 'text-text-muted'" />
            <span>预览服务</span>
            <span class="text-xs px-1.5 py-0.5 rounded"
              :class="state.enabled ? 'bg-primary-bg text-primary' : 'bg-surface-alt text-text-muted'">
              {{ state.enabled ? '已开启' : '已关闭' }}
            </span>
          </div>
          <button
            @click="setPreviewEnabled(!state.enabled)"
            class="text-xs px-2.5 py-1 border border-border rounded-md hover:bg-surface-alt cursor-pointer transition-colors"
          >
            {{ state.enabled ? '关闭服务' : '开启服务' }}
          </button>
        </div>

        <div class="flex justify-end gap-3">
          <button
            @click="state.open = false"
            class="px-4 py-1.5 text-sm text-text-muted border border-border rounded-md hover:bg-surface-alt cursor-pointer transition-colors"
          >
            关闭弹窗
          </button>
          <button
            @click="openResult"
            :disabled="!state.enabled"
            class="flex items-center gap-1.5 px-4 py-1.5 text-sm text-white bg-primary hover:bg-primary-dark rounded-md cursor-pointer font-medium disabled:opacity-50 disabled:cursor-not-allowed"
          >
            <ExternalLink :size="15" />
            打开站点
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
