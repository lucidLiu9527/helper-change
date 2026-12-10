<script setup lang="ts">
import {
  AlertDialogRoot,
  AlertDialogPortal,
  AlertDialogOverlay,
  AlertDialogContent,
  AlertDialogTitle,
  AlertDialogDescription,
  AlertDialogCancel,
  AlertDialogAction,
} from 'radix-vue'

defineProps<{
  open: boolean
  title: string
  description: string
  confirmText?: string
  danger?: boolean
}>()
const emit = defineEmits(['confirm', 'cancel'])
</script>

<template>
  <AlertDialogRoot :open="open" @update:open="(v) => { if (!v) emit('cancel') }">
    <AlertDialogPortal>
      <AlertDialogOverlay class="fixed inset-0 z-50 bg-black/30" />
      <AlertDialogContent class="fixed z-50 left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 w-full max-w-md bg-surface rounded-lg shadow-xl p-6">
        <AlertDialogTitle class="text-lg font-semibold mb-4">{{ title }}</AlertDialogTitle>
        <AlertDialogDescription class="text-sm text-text-muted mb-6">
          {{ description }}
        </AlertDialogDescription>
        <div class="flex justify-end gap-3">
          <AlertDialogCancel class="px-4 py-2 text-sm text-text-muted hover:text-text rounded-md cursor-pointer transition-colors">
            取消
          </AlertDialogCancel>
          <AlertDialogAction
            @click="emit('confirm')"
            class="px-4 py-2 text-sm text-white rounded-md cursor-pointer transition-colors font-medium"
            :class="danger ? 'bg-red-500 hover:bg-red-600' : 'bg-primary hover:bg-primary-dark'"
          >
            {{ confirmText || '确认' }}
          </AlertDialogAction>
        </div>
      </AlertDialogContent>
    </AlertDialogPortal>
  </AlertDialogRoot>
</template>
