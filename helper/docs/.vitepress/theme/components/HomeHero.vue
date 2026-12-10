<script setup>
import { withBase } from 'vitepress'
import { onMounted, onUnmounted, ref } from 'vue'
import gsap from 'gsap'
import HomeHeroImage from './HomeHeroImage.vue'

const hero = ref(null)
let mm = null

onMounted(() => {
  if (!hero.value) return
  mm = gsap.matchMedia()
  mm.add('(prefers-reduced-motion: no-preference)', () => {
    const ctx = gsap.context(() => {
      const tl = gsap.timeline({ defaults: { ease: 'power2.out' } })
      tl.from('.hero-logo-wrap', { autoAlpha: 0, scale: 0.88, y: 20, duration: 0.65 })
        .from('.hero-name', { autoAlpha: 0, y: 24, duration: 0.55 }, '-=0.25')
        .from('.hero-text', { autoAlpha: 0, y: 16, duration: 0.45 }, '-=0.3')
        .from('.hero-tagline', { autoAlpha: 0, y: 12, duration: 0.4 }, '-=0.25')
        .from('.action-button', { autoAlpha: 0, y: 14, stagger: 0.08, duration: 0.4 }, '-=0.2')
    }, hero.value)
    return () => ctx.revert()
  })
})

onUnmounted(() => mm?.revert())
</script>

<template>
  <div ref="hero" class="home-hero ambient-hero">
    <div class="hero-ambient-glow" aria-hidden="true" />
    <div class="hero-content">
      <HomeHeroImage />
      <p class="hero-label">HELP DOCS</p>
      <h1 class="hero-name">帮助文档中心</h1>
      <p class="hero-text">开源的文档管理与发布系统</p>
      <p class="hero-tagline">快速上手，高效管理，让知识触手可及</p>
      <div class="hero-actions">
        <a :href="withBase('/guide/quick-start/introduction')" class="action-button brand">开始使用</a>
        <a :href="withBase('/guide/quick-start/introduction')" class="action-button alt">了解更多</a>
        <a href="#" class="action-button alt">app下载</a>
      </div>
    </div>
  </div>
</template>

<style scoped>
.home-hero {
  position: relative;
  padding: clamp(4rem, 10vw, 6rem) 24px clamp(2.5rem, 6vw, 3rem);
  max-width: 960px;
  margin: 0 auto;
  overflow: hidden;
}

.hero-ambient-glow {
  position: absolute;
  top: 0;
  left: 50%;
  width: 480px;
  height: 480px;
  transform: translateX(-50%);
  border-radius: 50%;
  background: radial-gradient(circle, rgba(62, 207, 142, 0.1) 0%, transparent 65%);
  filter: blur(48px);
  pointer-events: none;
}

.hero-content {
  position: relative;
  text-align: center;
}

.hero-label {
  font-family: 'Source Code Pro', ui-monospace, monospace;
  font-size: 0.75rem;
  font-weight: 500;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--color-primary);
  margin: 0 0 12px;
}

.hero-name {
  font-size: clamp(2rem, 5vw, 3rem);
  font-weight: 700;
  line-height: 1.05;
  letter-spacing: -0.02em;
  color: var(--color-text);
  margin: 0 0 16px;
}

.hero-text {
  font-size: clamp(1.125rem, 2.5vw, 1.375rem);
  font-weight: 600;
  color: var(--color-text);
  margin: 0 0 12px;
}

.hero-tagline {
  font-size: 1rem;
  color: var(--color-text-secondary);
  margin: 0 0 clamp(2rem, 5vw, 2.5rem);
  line-height: 1.6;
  max-width: 36rem;
  margin-left: auto;
  margin-right: auto;
}

.hero-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  flex-wrap: wrap;
}

.action-button {
  display: inline-block;
  padding: 10px 28px;
  border-radius: 9999px;
  font-size: 16px;
  font-weight: 600;
  text-decoration: none;
  transition: background 0.15s, border-color 0.15s, color 0.15s, transform 0.15s, box-shadow 0.15s;
}

.action-button.brand {
  background-color: var(--color-primary);
  color: #171717;
  border: 1px solid rgba(62, 207, 142, 0.3);
}

.action-button.brand:hover {
  background-color: var(--color-primary-hover);
  color: #fafafa;
  box-shadow: 0 0 24px rgba(62, 207, 142, 0.2);
  transform: translateY(-1px);
}

.action-button.alt {
  background-color: var(--color-surface-alt);
  color: var(--color-text);
  border: 1px solid var(--color-border);
}

.action-button.alt:hover {
  background-color: var(--color-primary-soft);
  border-color: var(--color-primary);
  transform: translateY(-1px);
}

@media (prefers-reduced-motion: reduce) {
  .action-button { transition: none; }
  .action-button:hover { transform: none; }
}
</style>
