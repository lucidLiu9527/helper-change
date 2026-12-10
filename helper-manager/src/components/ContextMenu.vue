<script setup lang="ts">
import { ref } from 'vue'
import { Plus, Pencil, Trash2, FileText } from 'lucide-vue-next'

defineProps<{ x: number; y: number; items: { label: string; icon: string; danger?: boolean; action: () => void }[] }>()
const emit = defineEmits(['close'])
</script>

<template>
  <Teleport to="body">
    <div class="fixed inset-0 z-[60]" @click="emit('close')" @contextmenu.prevent="emit('close')">
      <div
        class="absolute bg-surface rounded-lg shadow-xl border border-border py-1 min-w-[160px] context-menu"
        :style="{ left: x + 'px', top: y + 'px' }"
      >
        <button
          v-for="(item, i) in items"
          :key="i"
          @click="item.action(); emit('close')"
          class="w-full flex items-center gap-2 px-3 py-2 text-sm text-left transition-colors cursor-pointer"
          :class="item.danger ? 'text-red-500 hover:bg-red-50' : 'text-text hover:bg-primary-bg'"
        >
          <FileText :size="14" v-if="item.icon === 'doc'" />
          <Plus :size="14" v-else-if="item.icon === 'add'" />
          <Pencil :size="14" v-else-if="item.icon === 'edit'" />
          <Trash2 :size="14" v-else-if="item.icon === 'delete'" />
          <FileText :size="14" v-else />
          {{ item.label }}
        </button>
      </div>
    </div>
  </Teleport>
</template>
