# 首屏 Vue 组件规范

## 组件清单

| 文件 | 职责 |
|------|------|
| HomeHero.vue | 首屏主视觉、标题、CTA |
| HomeFeatures.vue | 特性卡片网格 |
| HomeFooter.vue | 页脚链接与版权 |
| HomeHeroImage.vue | Hero 区插图/动画 |

## SFC 结构

```vue
<script setup lang="ts">
import { ref, onMounted } from 'vue'
// 可用：gsap、lucide-vue-next
</script>

<template>
  <!-- 语义化标签，注意 aria -->
</template>

<style scoped>
/* 使用 CSS 变量，避免硬编码品牌色 */
</style>
```

## 约束

- 单文件组件，不要拆成多个 export
- 图标从 `lucide-vue-next` 按需导入
- 动画优先 GSAP，注意 `prefers-reduced-motion`
- 不要使用未在预览环境注册的第三方库
