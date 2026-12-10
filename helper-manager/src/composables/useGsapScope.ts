import { onMounted, onUnmounted, type Ref } from 'vue'
import gsap from 'gsap'

/**
 * Scoped GSAP context with prefers-reduced-motion support (gsap.matchMedia).
 */
export function useGsapScope(
  scope: Ref<HTMLElement | null | undefined>,
  animate: (reduced: boolean) => void,
) {
  let mm: gsap.MatchMedia | null = null

  onMounted(() => {
    const el = scope.value
    if (!el) return

    mm = gsap.matchMedia()
    mm.add('(prefers-reduced-motion: reduce)', () => {
      const ctx = gsap.context(() => animate(true), el)
      return () => ctx.revert()
    })
    mm.add('(prefers-reduced-motion: no-preference)', () => {
      const ctx = gsap.context(() => animate(false), el)
      return () => ctx.revert()
    })
  })

  onUnmounted(() => {
    mm?.revert()
  })
}
