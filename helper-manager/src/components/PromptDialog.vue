<script setup lang="ts">
import { ref, watch } from 'vue'
import {
  DialogRoot,
  DialogPortal,
  DialogOverlay,
  DialogContent,
  DialogTitle,
  DialogDescription,
  DialogClose,
} from 'radix-vue'
import { X } from 'lucide-vue-next'

const props = defineProps<{
  open: boolean
  title?: string
  showCategory?: boolean
  categories?: { code: string; name: string }[]
}>()
const emit = defineEmits(['confirm', 'close'])
const slug = ref('')
const docTitle = ref('')
const category = ref('')

watch(() => props.open, (v) => {
  if (v) { slug.value = ''; docTitle.value = ''; category.value = props.categories?.[0]?.code || '' }
})

function onSubmit() {
  if (slug.value.trim() && docTitle.value.trim()) {
    emit('confirm', {
      slug: slug.value.trim(),
      title: docTitle.value.trim(),
      category: props.showCategory ? category.value : undefined,
    })
  }
}
</script>

<template>
  <DialogRoot :open="open" @update:open="(v) => { if (!v) emit('close') }">
    <DialogPortal>
      <DialogOverlay class="fixed inset-0 z-50 bg-black/30" />
      <DialogContent class="fixed z-50 left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 w-full max-w-md bg-surface rounded-lg shadow-xl p-6">
        <div class="flex items-center justify-between mb-5">
          <DialogTitle class="text-lg font-semibold">{{ title || '新增文档' }}</DialogTitle>
          <DialogClose class="p-1 text-text-muted hover:text-text rounded cursor-pointer">
            <X :size="20" />
          </DialogClose>
        </div>
        <DialogDescription class="text-sm text-text-muted mb-4">
          输入文档标识和标题
        </DialogDescription>
        <form @submit.prevent="onSubmit" class="space-y-4">
          <div v-if="showCategory && categories?.length">
            <label class="block text-sm font-medium text-text mb-1">所属分类（决定 footer/ 下的存放目录）</label>
            <select
              v-model="category"
              class="w-full px-3 py-2 border border-border rounded-md text-sm bg-surface focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary cursor-pointer"
            >
              <option v-for="c in categories" :key="c.code" :value="c.code">{{ c.name }}（{{ c.code }}）</option>
            </select>
          </div>
          <div>
            <label class="block text-sm font-medium text-text mb-1">文档标识 (slug)</label>
            <input
              v-model="slug"
              class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary"
              placeholder="如：workExample"
              autofocus
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-text mb-1">文档标题</label>
            <input
              v-model="docTitle"
              class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary"
              placeholder="如：安装部署"
            />
          </div>
          <div class="flex justify-end gap-3 pt-2">
            <DialogClose class="px-4 py-2 text-sm text-text-muted hover:text-text rounded-md cursor-pointer">
              取消
            </DialogClose>
            <button
              type="submit"
              class="px-4 py-2 text-sm text-white bg-primary hover:bg-primary-dark rounded-md cursor-pointer font-medium disabled:opacity-50"
              :disabled="!slug.trim() || !docTitle.trim()"
            >
              创建
            </button>
          </div>
        </form>
      </DialogContent>
    </DialogPortal>
  </DialogRoot>
</template>
