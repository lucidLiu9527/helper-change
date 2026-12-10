<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { toast } from 'vue-sonner'
import { ApiError } from '@/api/request'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { BookOpen, Archive, Feather, User, Lock, Eye, EyeOff, Loader2, ArrowRight, Zap } from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const showPassword = ref(false)
const error = ref('')

const features = [
  { icon: BookOpen, title: '文档管理', desc: 'Markdown 编辑与分类组织' },
  { icon: Archive, title: '草稿与发布', desc: '编辑存草稿，确认后发布' },
  { icon: Feather, title: '站点构建', desc: '同步并打包静态文档站' },
]

async function handleLogin() {
  error.value = ''
  if (!username.value.trim() || !password.value) {
    error.value = '请输入用户名和密码'
    return
  }
  try {
    await auth.login(username.value, password.value)
    toast.success('登录成功')
    router.push('/')
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : '登录失败，请检查账号密码'
  }
}
</script>

<template>
  <div class="login-page">
    <header class="login-header">
      <div class="login-header-brand">
        <div class="login-logo-mark"><Zap :size="18" /></div>
        <div>
          <p class="login-header-title">Helper Manager</p>
          <p class="login-header-sub">帮助文档中心</p>
        </div>
      </div>
      <ThemeToggle />
    </header>

    <div class="login-container">
      <section class="login-hero">
        <p class="section-label">DOCUMENT CMS</p>
        <h1 class="login-display">文档管理后台</h1>
        <p class="login-lead">
          面向技术文档的编辑与发布工具。左侧组织内容，右侧专注写作，一键构建静态站点。
        </p>

        <div class="login-feature-grid">
          <article v-for="(feat, i) in features" :key="feat.title" class="login-feature-card">
            <span class="login-feature-num">{{ String(i + 1).padStart(2, '0') }}</span>
            <div class="login-feature-icon"><component :is="feat.icon" :size="18" /></div>
            <div class="min-w-0">
              <p class="text-sm font-semibold text-text">{{ feat.title }}</p>
              <p class="text-xs text-text-muted mt-1 leading-relaxed">{{ feat.desc }}</p>
            </div>
          </article>
        </div>
      </section>

      <section class="login-aside">
        <div class="login-card">
          <h2 class="login-card-title">登录</h2>
          <p class="login-card-desc">使用管理员账号进入后台</p>

          <form @submit.prevent="handleLogin" class="space-y-5">
            <div>
              <label for="username" class="block text-xs font-medium text-text-muted uppercase tracking-wide mb-2">用户名</label>
              <div class="input-wrap">
                <User :size="16" class="input-icon" />
                <input id="username" v-model="username" type="text" autocomplete="username"
                  placeholder="请输入用户名" class="input-field" />
              </div>
            </div>

            <div>
              <label for="password" class="block text-xs font-medium text-text-muted uppercase tracking-wide mb-2">密码</label>
              <div class="input-wrap">
                <Lock :size="16" class="input-icon" />
                <input id="password" v-model="password" :type="showPassword ? 'text' : 'password'"
                  autocomplete="current-password" placeholder="请输入密码"
                  class="input-field has-toggle" />
                <button type="button" tabindex="-1" class="input-toggle-btn"
                  :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                  @click="showPassword = !showPassword">
                  <EyeOff v-if="showPassword" :size="16" />
                  <Eye v-else :size="16" />
                </button>
              </div>
            </div>

            <div v-if="error" role="alert" class="alert-error">{{ error }}</div>

            <button type="submit" :disabled="auth.loggingIn" class="btn-primary">
              <Loader2 v-if="auth.loggingIn" :size="16" class="animate-spin" />
              <template v-else>登录 <ArrowRight :size="16" /></template>
            </button>

            <p class="text-[11px] text-text-faint leading-relaxed text-center">
              本地开发默认账号 <code class="text-text-muted">admin</code> / <code class="text-text-muted">admin123</code>，可在 <code class="text-text-muted">.env</code> 或 <code class="text-text-muted">application.yaml</code> 修改
            </p>
          </form>
        </div>
      </section>
    </div>
  </div>
</template>
