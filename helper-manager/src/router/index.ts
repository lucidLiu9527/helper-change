import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const EditorView = () => import('@/views/EditorView.vue')
const LoginView = () => import('@/views/LoginView.vue')

const router = createRouter({
  history: createWebHistory('/helper-change/'),
  routes: [
    { path: '/login', name: 'login', component: LoginView, meta: { public: true } },
    { path: '/', name: 'editor', component: EditorView },
  ],
})

router.beforeEach(async (to) => {
  if (to.meta.public) return true
  const auth = useAuthStore()
  if (!auth.sessionChecked) {
    await auth.checkSession()
  }
  if (!auth.isLoggedIn) return { name: 'login' }
  return true
})

export default router
