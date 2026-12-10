<script setup>
import { onMounted, ref } from 'vue'
import gsap from 'gsap'

const heroImage = ref(null)
const glowPrimary = ref(null)
const glowSecondary = ref(null)
const glowTertiary = ref(null)

onMounted(() => {
  gsap.set(heroImage.value, { opacity: 0, scale: 0.8, y: 30 })
  gsap.set(glowPrimary.value, { opacity: 0, scale: 0.5 })
  gsap.set(glowSecondary.value, { opacity: 0, scale: 0.5 })
  gsap.set(glowTertiary.value, { opacity: 0, scale: 0.5 })

  const tl = gsap.timeline()
  
  tl.to(heroImage.value, {
    opacity: 1, scale: 1, y: 0,
    duration: 1.2, ease: 'elastic.out(1, 0.5)'
  })
  .to(glowPrimary.value, {
    opacity: 0.5, scale: 1, duration: 1.5,
    ease: 'power2.out', clearProps: 'all'
  }, "-=0.8")
  .to(glowSecondary.value, {
    opacity: 0.35, scale: 1, duration: 1.5,
    ease: 'power2.out', clearProps: 'all'
  }, "-=1.2")
  .to(glowTertiary.value, {
    opacity: 0.2, scale: 1, duration: 1.5,
    ease: 'power2.out', clearProps: 'all'
  }, "-=1.0")
})
</script>

<template>
  <div class="hero-image-container hero-logo-wrap">
    <div ref="glowPrimary" class="image-glow glow-primary"></div>
    <div ref="glowSecondary" class="image-glow glow-secondary"></div>
    <div ref="glowTertiary" class="image-glow glow-tertiary"></div>
    <div class="glass-ring ring-outer"></div>
    <div class="glass-ring ring-inner"></div>
    <div class="image-src-wrapper">
      <img ref="heroImage" class="image-src" src="/logo.svg" alt="Logo" />
    </div>
  </div>
</template>

<style scoped>
.hero-image-container {
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  width: 320px;
  height: 320px;
  margin: 0 auto;
}

.image-glow {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  z-index: 0;
}

.glow-primary {
  width: 280px;
  height: 280px;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.4), transparent 70%);
  filter: blur(80px);
  animation: orb-drift-1 20s ease-in-out infinite;
}

.dark .glow-primary {
  background: radial-gradient(circle, rgba(99, 102, 241, 0.5), transparent 70%);
}

.glow-secondary {
  width: 220px;
  height: 220px;
  background: radial-gradient(circle, rgba(139, 92, 246, 0.3), transparent 70%);
  filter: blur(60px);
  animation: orb-drift-2 25s ease-in-out infinite;
}

.glow-tertiary {
  width: 200px;
  height: 200px;
  background: radial-gradient(circle, rgba(245, 158, 11, 0.2), transparent 70%);
  filter: blur(50px);
  animation: orb-drift-3 22s ease-in-out infinite;
}

.glass-ring {
  position: absolute;
  border-radius: 50%;
  z-index: 1;
  pointer-events: none;
}

.ring-outer {
  width: 280px;
  height: 280px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(20px) saturate(150%);
  -webkit-backdrop-filter: blur(20px) saturate(150%);
  animation: float-ring 8s ease-in-out infinite;
}

.ring-inner {
  width: 200px;
  height: 200px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(16px) saturate(140%);
  -webkit-backdrop-filter: blur(16px) saturate(140%);
  animation: float-ring 6s ease-in-out infinite reverse;
}

.image-src-wrapper {
  position: relative;
  z-index: 10;
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  animation: float 6s ease-in-out infinite;
}

.image-src {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  filter: drop-shadow(0 8px 32px rgba(59, 130, 246, 0.15));
}

@keyframes float {
  0% { transform: translateY(-10px); }
  50% { transform: translateY(10px); }
  100% { transform: translateY(-10px); }
}

@keyframes float-ring {
  0%, 100% { transform: rotate(0deg) scale(1); }
  50% { transform: rotate(180deg) scale(1.02); }
}

@keyframes orb-drift-1 {
  0%, 100% { opacity: 0.4; transform: translate(-50%, -50%) scale(0.9) translate(0, 0); }
  25% { transform: translate(-50%, -50%) scale(1.1) translate(30px, 20px); }
  50% { transform: translate(-50%, -50%) scale(0.95) translate(10px, 40px); }
  75% { transform: translate(-50%, -50%) scale(1.05) translate(-20px, 15px); }
}

@keyframes orb-drift-2 {
  0%, 100% { opacity: 0.35; transform: translate(-50%, -50%) scale(1) translate(0, 0); }
  33% { transform: translate(-50%, -50%) scale(1.05) translate(-25px, 15px); }
  66% { transform: translate(-50%, -50%) scale(0.9) translate(15px, -20px); }
}

@keyframes orb-drift-3 {
  0%, 100% { opacity: 0.2; transform: translate(-50%, -50%) scale(1) translate(0, 0); }
  50% { transform: translate(-50%, -50%) scale(1.15) translate(20px, -25px); }
}

@media (max-width: 640px) {
  .hero-image-container {
    width: 220px;
    height: 220px;
  }
  
  .glow-primary { width: 200px; height: 200px; filter: blur(60px); }
  .glow-secondary { width: 160px; height: 160px; filter: blur(40px); }
  .glow-tertiary { width: 140px; height: 140px; filter: blur(35px); }
  .ring-outer { width: 190px; height: 190px; }
  .ring-inner { width: 140px; height: 140px; }
}
</style>
