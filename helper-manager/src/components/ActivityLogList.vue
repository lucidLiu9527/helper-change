<script setup lang="ts">
import type { ActivityItem } from '@/types'
import { ACTIVITY_ICONS, ACTIVITY_ICON_COLORS } from '@/utils/activityIcons'

defineProps<{
  items: ActivityItem[]
  detailed?: boolean
}>()

function formatTime(ts: number) {
  return new Date(ts).toLocaleString('zh-CN', {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}
</script>

<template>
  <ul class="ai-activity-list" :class="{ 'ai-activity-list--detailed': detailed }">
    <li v-for="a in items" :key="a.id">
      <span class="ai-activity-icon" :style="{ color: ACTIVITY_ICON_COLORS[a.type] }">
        <component :is="ACTIVITY_ICONS[a.type]" :size="14" stroke-width="2" />
      </span>
      <div class="flex-1 min-w-0">
        <p class="ai-activity-summary" :class="{ truncate: !detailed }">{{ a.summary }}</p>
        <p class="text-[10px] text-text-faint">
          {{ a.user }}
          <template v-if="detailed && a.docTitle"> · {{ a.docTitle }}</template>
          · {{ formatTime(a.at) }}
        </p>
      </div>
    </li>
  </ul>
</template>
