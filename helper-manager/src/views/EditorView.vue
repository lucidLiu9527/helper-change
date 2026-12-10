<script setup lang="ts">
import { ref, onMounted } from 'vue'
import CategoryTree from '@/components/CategoryTree.vue'
import DocumentEditor from '@/components/DocumentEditor.vue'
import HomepageSidebar from '@/components/HomepageSidebar.vue'
import HomepageFileEditor from '@/components/HomepageFileEditor.vue'
import HomepageDocEditor from '@/components/HomepageDocEditor.vue'
import HomepageSettingsEditor from '@/components/HomepageSettingsEditor.vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import { useHomepageStore } from '@/stores/homepage'
import { useAuthStore } from '@/stores/auth'
import { Toaster } from 'vue-sonner'
import { useDocStore } from '@/stores/document'
import { useAiStore } from '@/stores/ai'
import { Zap, LayoutDashboard, LogOut, PenLine, Bot, PanelLeftClose, PanelLeft } from 'lucide-vue-next'

const store = useDocStore()
const aiStore = useAiStore()
const homepageStore = useHomepageStore()
const authStore = useAuthStore()
const activeTab = ref<'docs' | 'homepage'>('docs')
const sidebarCollapsed = ref(localStorage.getItem('helper-sidebar-collapsed') === 'true')

function toggleSidebar() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  localStorage.setItem('helper-sidebar-collapsed', String(sidebarCollapsed.value))
}

async function logout() {
  await authStore.logout()
  window.location.href = '/helper-change/login'
}

function toggleAi() {
  const hasTarget = activeTab.value === 'homepage'
    ? Boolean(homepageStore.currentFile || homepageStore.currentDoc)
    : Boolean(store.currentDoc)
  if (!hasTarget && !aiStore.configured) {
    aiStore.activeTab = 'settings'
  }
  aiStore.setSidebarOpen(!aiStore.sidebarOpen)
}

onMounted(async () => {
  await store.fetchCategories()
})
</script>

<template>
  <div class="app-shell">
    <header class="app-header">
      <div class="app-header-brand">
        <div class="app-logo-icon"><Zap :size="18" /></div>
        <div class="app-header-brand-text">
          <p class="app-header-name">Helper Manager</p>
          <p class="app-header-meta">帮助文档中心</p>
        </div>
      </div>

      <nav class="app-header-nav" aria-label="主导航">
        <button
          type="button"
          class="app-header-tab"
          :class="{ active: activeTab === 'docs' }"
          @click="activeTab = 'docs'"
        >
          文档管理
        </button>
        <button
          type="button"
          class="app-header-tab"
          :class="{ active: activeTab === 'homepage' }"
          @click="activeTab = 'homepage'"
        >
          首屏管理
        </button>
      </nav>

      <div class="app-header-actions">
        <button
          type="button"
          class="app-header-ai-btn"
          :class="{ active: aiStore.sidebarOpen }"
          title="AI 助手"
          @click="toggleAi"
        >
          <Bot :size="16" />
          <span>AI 助手</span>
        </button>
        <ThemeToggle />
      </div>
    </header>

    <div class="app-body">
      <aside class="app-sidebar" :class="{ collapsed: sidebarCollapsed }">
        <div class="app-sidebar-inner" v-show="!sidebarCollapsed">
          <CategoryTree v-show="activeTab === 'docs'" />
          <HomepageSidebar v-show="activeTab === 'homepage'" />

          <div class="app-sidebar-footer">
            <div class="app-user-row">
              <div class="app-user-avatar">A</div>
              <div class="flex-1 min-w-0">
                <p class="text-xs font-medium text-text truncate">已登录</p>
                <p class="text-[11px] text-text-muted">文档管理员</p>
              </div>
              <button @click="logout" title="退出登录"
                class="p-1.5 rounded-md text-text-muted hover:text-text hover:bg-surface cursor-pointer transition-colors">
                <LogOut :size="15" />
              </button>
            </div>
          </div>
        </div>

        <button
          type="button"
          class="app-sidebar-toggle"
          :title="sidebarCollapsed ? '展开侧栏' : '收起侧栏'"
          @click="toggleSidebar"
        >
          <PanelLeft v-if="sidebarCollapsed" :size="16" />
          <PanelLeftClose v-else :size="16" />
        </button>
      </aside>

      <main class="app-main">
        <DocumentEditor v-if="activeTab === 'docs'" />
        <template v-else>
          <HomepageFileEditor v-if="homepageStore.currentFile" />
          <HomepageDocEditor v-else-if="homepageStore.currentDoc" />
          <HomepageSettingsEditor v-else-if="homepageStore.showSettings" />
          <div class="app-empty" v-else>
            <div class="app-empty-card">
              <div class="app-empty-icon">
                <LayoutDashboard :size="28" />
              </div>
              <p class="text-base font-semibold text-text mb-1">选择内容开始编辑</p>
              <p class="text-sm text-text-muted leading-relaxed">
                从左侧选择模板文件、首屏文档或站点配置
              </p>
              <div class="flex items-center justify-center gap-1.5 mt-4 text-xs text-text-muted">
                <PenLine :size="13" />
                <span>支持 Markdown 与 Vue 模板编辑</span>
              </div>
            </div>
          </div>
        </template>
      </main>
    </div>

    <Toaster position="bottom-right" richColors closeButton />
  </div>
</template>
