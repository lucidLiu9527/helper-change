<script setup lang="ts">
import { Database, Users, GitBranch, Calendar, FileText, BarChart } from 'lucide-vue-next'
import { onMounted, ref } from 'vue'
import gsap from 'gsap'

const featuresGrid = ref<HTMLElement | null>(null)

const features = [
  {
    icon: Database,
    title: '内容管理',
    desc: '分类与文档树统一组织内容，结构清晰、检索方便。',
    no: '01'
  },
  {
    icon: Users,
    title: '多人协作',
    desc: '文档评论与协作快照，团队共同维护知识库。',
    no: '02'
  },
  {
    icon: GitBranch,
    title: '一键发布',
    desc: '仅发布 PUBLISHED 文档，构建产物为纯静态站点。',
    no: '03'
  },
  {
    icon: Calendar,
    title: '首页配置',
    desc: 'Vue 组件驱动文档站首页，可视化调整无需改代码。',
    no: '04'
  },
  {
    icon: FileText,
    title: '可视化编辑',
    desc: 'Milkdown 所见即所得编辑 Markdown，支持 AI 辅助写作。',
    no: '05'
  },
  {
    icon: BarChart,
    title: '构建日志',
    desc: '构建过程实时透传，历史记录持久化可查。',
    no: '06'
  }
]

onMounted(() => {
  if (!featuresGrid.value) return
  const cards = featuresGrid.value.querySelectorAll('.feature-card')
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  if (prefersReducedMotion) {
    gsap.set(cards, { y: 0, opacity: 1, scale: 1 })
    return
  }

  gsap.set(cards, { y: 50, opacity: 0, scale: 0.95 })
  gsap.to(cards, {
    y: 0, opacity: 1, scale: 1,
    duration: 0.8, stagger: 0.1,
    ease: 'back.out(1.2)', delay: 0.3
  })
})
</script>

<template>
  <section class="features-wrapper" aria-labelledby="features-title">
    <header class="features-header">
      <span class="eyebrow">PRODUCT CAPABILITIES</span>
      <h2 id="features-title" class="section-title">核心能力</h2>
      <p class="section-subtitle">从内容维护到站点发布的一站式解决方案</p>
    </header>

    <ul class="features-grid" ref="featuresGrid" role="list">
      <li
        v-for="item in features"
        :key="item.no"
        class="feature-card"
        :aria-labelledby="`feature-title-${item.no}`"
      >
        <div class="card-glow" aria-hidden="true"></div>
        <span class="card-no" aria-hidden="true">{{ item.no }}</span>

        <div class="card-body">
          <div class="icon-wrapper" aria-hidden="true">
            <component
              :is="item.icon"
              :size="28"
              stroke-width="1.5"
              aria-hidden="true"
              focusable="false"
            />
          </div>
          <div class="card-text">
            <h3 :id="`feature-title-${item.no}`">{{ item.title }}</h3>
            <span class="card-divider" aria-hidden="true"></span>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </li>
    </ul>
  </section>
</template>

<style scoped>
/* ============ 容器 ============ */
.features-wrapper {
  padding: clamp(40px, 6vw, 72px) clamp(20px, 4vw, 48px) clamp(72px, 9vw, 120px);
  max-width: 1200px;
  margin: 0 auto;
  position: relative;
  z-index: 2;
}

/* ============ 头部 ============ */
.features-header {
  text-align: center;
  margin-bottom: clamp(40px, 6vw, 72px);
  padding: 0 clamp(8px, 2vw, 24px);
}

.eyebrow {
  display: inline-block;
  font-size: clamp(12px, 1.1vw, 13px);
  font-weight: 600;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--color-primary);
  margin-bottom: 14px;
}

.section-title {
  font-size: clamp(24px, 3.5vw, 34px);
  font-weight: 700;
  color: var(--color-text);
  margin: 0 0 14px;
  letter-spacing: -0.5px;
  line-height: 1.2;
  background: linear-gradient(120deg, var(--color-text) 0%, var(--color-text-secondary) 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.section-subtitle {
  font-size: clamp(14px, 1.4vw, 18px);
  color: var(--color-text-secondary);
  max-width: 560px;
  margin: 0 auto;
  line-height: 1.6;
}

/* ============ 网格 ============ */
.features-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: clamp(16px, 2.2vw, 26px);
  margin: 0;
  padding: 0;
  list-style: none;
}

@media (min-width: 640px) {
  .features-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (min-width: 1024px) {
  .features-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

/* ============ 卡片 ============ */
.feature-card {
  position: relative;
  background-color: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: 20px;
  padding: clamp(24px, 3vw, 40px) clamp(20px, 2.5vw, 36px);
  text-align: left;
  transition:
    transform 400ms cubic-bezier(0.25, 1, 0.5, 1),
    border-color 400ms cubic-bezier(0.25, 1, 0.5, 1),
    box-shadow 400ms cubic-bezier(0.25, 1, 0.5, 1);
  overflow: hidden;
  box-shadow: 0 4px 24px -8px rgba(0, 0, 0, 0.05);
  will-change: transform;
}

.dark .feature-card {
  background-color: rgba(24, 24, 27, 0.4);
  border-color: rgba(63, 63, 70, 0.4);
  box-shadow: 0 4px 24px -8px rgba(0, 0, 0, 0.2);
}

/* 光晕装饰 */
.card-glow {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: radial-gradient(circle at 50% 0%, rgba(45, 75, 184, 0.4) 0%, transparent 60%);
  opacity: 0;
  transition: opacity 500ms ease;
  pointer-events: none;
  z-index: 0;
}

.dark .card-glow {
  background: radial-gradient(circle at 50% 0%, rgba(248, 246, 240, 0.15) 0%, transparent 70%);
}

/* 序号角标 */
.card-no {
  position: absolute;
  top: clamp(18px, 2vw, 22px);
  right: clamp(20px, 2.5vw, 26px);
  font-size: clamp(13px, 1.2vw, 14px);
  font-weight: 700;
  letter-spacing: 0.08em;
  color: var(--color-text-secondary);
  opacity: 0.22;
  z-index: 2;
  font-variant-numeric: tabular-nums;
  transition:
    opacity 400ms cubic-bezier(0.25, 1, 0.5, 1),
    color 400ms cubic-bezier(0.25, 1, 0.5, 1);
}

.feature-card:hover .card-no {
  opacity: 0.6;
  color: var(--color-primary);
}

/* hover 效果 */
.feature-card:hover {
  transform: translateY(-8px);
  border-color: rgba(45, 75, 184, 0.5);
  box-shadow: 0 20px 40px -12px rgba(29, 59, 159, 0.18);
}

.dark .feature-card:hover {
  border-color: rgba(248, 246, 240, 0.45);
  box-shadow: 0 20px 40px -12px rgba(0, 0, 0, 0.55);
}

.feature-card:hover .card-glow {
  opacity: 0.08;
}

.dark .feature-card:hover .card-glow {
  opacity: 1;
}

/* ============ 卡片内容 ============ */
.card-body {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
}

.icon-wrapper {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: clamp(48px, 5vw, 56px);
  height: clamp(48px, 5vw, 56px);
  border-radius: 16px;
  background: linear-gradient(135deg, var(--color-surface-alt), var(--color-surface));
  color: var(--color-primary);
  margin-bottom: clamp(20px, 2vw, 24px);
  box-shadow: inset 0 1px 1px rgba(255, 255, 255, 0.5), 0 2px 8px rgba(0, 0, 0, 0.05);
  transition:
    background 400ms cubic-bezier(0.25, 1, 0.5, 1),
    color 400ms cubic-bezier(0.25, 1, 0.5, 1),
    transform 400ms cubic-bezier(0.25, 1, 0.5, 1),
    box-shadow 400ms cubic-bezier(0.25, 1, 0.5, 1);
}

.dark .icon-wrapper {
  background: linear-gradient(135deg, rgba(63, 63, 70, 0.4), rgba(39, 39, 42, 0.4));
  box-shadow: inset 0 1px 1px rgba(255, 255, 255, 0.05), 0 2px 8px rgba(0, 0, 0, 0.2);
  color: var(--color-text);
}

.feature-card:hover .icon-wrapper {
  background: var(--color-primary);
  color: #ffffff;
  transform: scale(1.1) rotate(-5deg);
  box-shadow: 0 8px 16px rgba(29, 59, 159, 0.3);
}

.dark .feature-card:hover .icon-wrapper {
  background: var(--color-primary);
  color: #0a0a0f;
  box-shadow: 0 8px 16px rgba(248, 246, 240, 0.25);
}

/* 文字区 */
.card-text h3 {
  font-size: clamp(17px, 1.7vw, 21px);
  font-weight: 600;
  color: var(--color-text);
  margin: 0;
  letter-spacing: -0.3px;
  line-height: 1.35;
}

.card-divider {
  display: block;
  width: 32px;
  height: 2px;
  border-radius: 2px;
  background: var(--color-primary);
  opacity: 0.35;
  margin: 12px 0 14px;
  transition:
    width 400ms cubic-bezier(0.25, 1, 0.5, 1),
    opacity 400ms ease;
}

.feature-card:hover .card-divider {
  width: 52px;
  opacity: 0.8;
}

.card-text p {
  font-size: clamp(14px, 1.3vw, 15px);
  color: var(--color-text-secondary);
  margin: 0;
  line-height: 1.65;
}

/* ============ 响应式微调 ============ */
@media (max-width: 600px) {
  .features-header {
    margin-bottom: 32px;
  }

  .feature-card {
    border-radius: 16px;
  }
}

/* ============ 无障碍：减少动效 ============ */
@media (prefers-reduced-motion: reduce) {
  .feature-card,
  .card-no,
  .card-glow,
  .icon-wrapper,
  .card-divider {
    transition: none !important;
  }

  .feature-card:hover {
    transform: none;
  }

  .feature-card:hover .icon-wrapper {
    transform: none;
  }

  .feature-card:hover .card-divider {
    width: 32px;
  }
}
</style>