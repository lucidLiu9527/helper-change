<script setup lang="ts">
import { ref, watch } from 'vue'
import { useDocStore } from '@/stores/document'
import { X } from 'lucide-vue-next'

const props = defineProps<{ open: boolean; category: any }>()
const emit = defineEmits(['close', 'saved'])

const store = useDocStore()
const name = ref('')
const code = ref('')

watch(() => props.open, (isOpen) => {
  if (isOpen) {
    if (props.category) {
      name.value = props.category.name
      code.value = props.category.code
    } else {
      name.value = ''
      code.value = ''
    }
  }
})

async function handleSubmit() {
  if (!name.value.trim() || !code.value.trim()) return
  const data = { name: name.value.trim(), code: code.value.trim() }
  if (props.category) {
    await store.updateCategory(props.category.id, data)
  } else {
    await store.createCategory(data)
  }
  emit('saved')
}

function onClose() {
  emit('close')
}
</script>

<template>
  <Teleport to="body">
    <div v-if="open" class="fixed inset-0 z-50 flex items-center justify-center">
      <div class="absolute inset-0 bg-black/30" @click="onClose" />
      <div class="relative bg-surface rounded-lg shadow-xl w-full max-w-md p-6 mx-4">
        <div class="flex items-center justify-between mb-5">
          <h2 class="text-lg font-semibold">{{ category ? '编辑分类' : '新增分类' }}</h2>
          <button @click="onClose" class="p-1 text-text-muted hover:text-text rounded cursor-pointer">
            <X :size="20" />
          </button>
        </div>
        <form @submit.prevent="handleSubmit" class="space-y-4">
          <div>
            <label class="block text-sm font-medium text-text mb-1">分类名称</label>
            <input
              v-model="name"
              class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-shadow"
              placeholder="如：快速开始"
              autofocus
            />
          </div>
          <div>
            <label class="block text-sm font-medium text-text mb-1">分类编码</label>
            <input
              v-model="code"
              class="w-full px-3 py-2 border border-border rounded-md text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-shadow"
              placeholder="如：asset"
              :disabled="!!category"
            />
          </div>
          <div class="flex justify-end gap-3 pt-2">
            <button
              type="button"
              @click="onClose"
              class="px-4 py-2 text-sm text-text-muted hover:text-text rounded-md cursor-pointer transition-colors"
            >取消</button>
            <button
              type="submit"
              class="px-4 py-2 text-sm text-white bg-primary hover:bg-primary-dark rounded-md cursor-pointer transition-colors font-medium"
            >{{ category ? '保存' : '创建' }}</button>
          </div>
        </form>
      </div>
    </div>
  </Teleport>
</template>
