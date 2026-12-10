<script setup lang="ts">
import { onMounted } from 'vue'
import { useThemeStore } from '@/stores/theme'
import SitePreviewModal from './components/SitePreviewModal.vue'

const theme = useThemeStore()
onMounted(() => theme.init())
</script>

<template>
  <RouterView />
  <SitePreviewModal />
</template>
