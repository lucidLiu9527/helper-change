import DefaultTheme from 'vitepress/theme'
import 'viewerjs/dist/viewer.min.css'
import imageViewer from 'vitepress-plugin-image-viewer'
import vImageViewer from 'vitepress-plugin-image-viewer/lib/vImageViewer.vue'
import { useRoute, useData } from 'vitepress'
import './custom.css'
import { onMounted, watch, h } from 'vue'
import gsap from 'gsap'
import Icon from './components/Icon.vue'
import HomeFeatures from './components/HomeFeatures.vue'
import HomeHeroImage from './components/HomeHeroImage.vue'
import HomeFooter from './components/HomeFooter.vue'
import LegalLayout from './components/LegalLayout.vue'

export default {
  ...DefaultTheme,
  Layout: () => {
    const { frontmatter } = useData()
    return h(DefaultTheme.Layout, null, {
      'home-hero-image': () => h(HomeHeroImage),
      'layout-bottom': () => frontmatter.value.layout === 'home' ? h(HomeFooter) : null
    })
  },
  enhanceApp(ctx) {
    if (DefaultTheme.enhanceApp) {
      DefaultTheme.enhanceApp(ctx)
    }
    ctx.app.component('vImageViewer', vImageViewer)
    ctx.app.component('Icon', Icon)
    ctx.app.component('HomeFeatures', HomeFeatures)
    ctx.app.component('LegalLayout', LegalLayout)
  },
  setup() {
    const route = useRoute()
    imageViewer(route)
  }
}
