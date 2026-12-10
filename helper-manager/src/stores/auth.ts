import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { get, post } from '@/api/request'

export const useAuthStore = defineStore('auth', () => {
  const username = ref<string | null>(null)
  const loggingIn = ref(false)
  const sessionChecked = ref(false)

  const isLoggedIn = computed(() => !!username.value)

  async function checkSession() {
    try {
      const res = await get<{ username: string }>('/auth/me')
      username.value = res.data?.username ?? null
    } catch {
      username.value = null
    } finally {
      sessionChecked.value = true
    }
  }

  async function login(user: string, password: string) {
    loggingIn.value = true
    try {
      const res = await post<{ username: string }>('/auth/login', { username: user, password })
      username.value = res.data?.username ?? user
      sessionChecked.value = true
      return true
    } finally {
      loggingIn.value = false
    }
  }

  async function logout() {
    try {
      await post('/auth/logout')
    } catch {
      // 忽略网络错误，本地仍清除会话态
    }
    username.value = null
    sessionChecked.value = true
  }

  return { username, loggingIn, sessionChecked, isLoggedIn, checkSession, login, logout }
})
