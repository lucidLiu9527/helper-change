<script setup lang="ts">
import { Moon, Sun } from 'lucide-vue-next'
import { useThemeStore } from '@/stores/theme'

const theme = useThemeStore()
</script>

<template>
  <button
    type="button"
    class="theme-toggle"
    :aria-label="theme.isDark ? '切换到浅色模式' : '切换到深色模式'"
    :title="theme.isDark ? '浅色模式' : '深色模式'"
    @click="theme.toggle()"
  >
    <Sun v-if="theme.isDark" :size="16" />
    <Moon v-else :size="16" />
  </button>
</template>
