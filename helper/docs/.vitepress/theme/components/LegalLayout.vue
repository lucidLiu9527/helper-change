<script setup>
</script>

<template>
  <div class="legal-page">
    <div class="legal-content">
      <slot />
    </div>
    <aside class="legal-aside">
      <div class="ad-placeholder">
        <span>广告位</span>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.legal-page {
  display: flex;
  gap: 24px;
  max-width: 1200px;
  margin: 0 auto;
  padding: 32px 24px;
}

.legal-content {
  flex: 1;
  min-width: 0;
}

.legal-aside {
  width: 240px;
  flex-shrink: 0;
  position: sticky;
  top: calc(var(--vp-nav-height, 64px) + 24px);
  height: fit-content;
}

.ad-placeholder {
  background: var(--vp-c-bg-soft);
  border: 2px dashed var(--vp-c-divider);
  border-radius: 8px;
  padding: 60px 20px;
  text-align: center;
  color: var(--vp-c-text-2);
  font-size: 14px;
}

.ad-placeholder span {
  display: block;
  padding: 8px 16px;
  background: var(--vp-c-bg);
  border-radius: 4px;
}

@media (max-width: 960px) {
  .legal-aside {
    display: none;
  }
}
</style>