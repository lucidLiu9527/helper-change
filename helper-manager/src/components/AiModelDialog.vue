<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { X, ChevronRight, ChevronDown } from 'lucide-vue-next'
import { PROVIDERS, type ProviderId } from '@/ai/providers'
import type { SavedModel } from '@/stores/ai'
import { toast } from 'vue-sonner'

const props = defineProps<{
  open: boolean
  editModel?: SavedModel | null
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'save', model: {
    id?: number
    label: string
    providerId: ProviderId
    model: string
    baseUrl: string
    apiKey?: string
    contextWindow?: number
  }): void
}>()

const tab = ref<'provider' | 'custom'>('provider')
const showAdvanced = ref(false)

const label = ref('')
const providerId = ref<ProviderId>('deepseek')
const model = ref(PROVIDERS.deepseek.defaultModel)
const apiKey = ref('')
const baseUrl = ref('')
const customModel = ref('')
const contextWindow = ref('')

const provider = computed(() => PROVIDERS[providerId.value])
const isEdit = computed(() => Boolean(props.editModel))

watch(() => props.open, (open) => {
  if (!open) return
  if (props.editModel) {
    const m = props.editModel
    tab.value = m.providerId === 'custom' ? 'custom' : 'provider'
    label.value = m.label
    providerId.value = m.providerId
    model.value = m.model
    apiKey.value = ''
    baseUrl.value = m.baseUrl || ''
    customModel.value = m.providerId === 'custom' ? m.model : ''
    contextWindow.value = m.contextWindow ? String(m.contextWindow) : ''
  } else {
    tab.value = 'provider'
    label.value = ''
    providerId.value = 'deepseek'
    model.value = PROVIDERS.deepseek.defaultModel
    apiKey.value = ''
    baseUrl.value = ''
    customModel.value = ''
    contextWindow.value = ''
    showAdvanced.value = false
  }
})

watch(providerId, (id) => {
  if (id !== 'custom') model.value = PROVIDERS[id].defaultModel
})

function submit() {
  const key = apiKey.value.trim()
  if (!isEdit.value && !key) {
    toast.error('请填写 API 密钥')
    return
  }

  if (tab.value === 'custom') {
    const url = baseUrl.value.trim()
    const m = customModel.value.trim()
    if (!url || !m) {
      toast.error('请填写 API 地址与模型名称')
      return
    }
    emit('save', {
      id: props.editModel?.id,
      label: label.value.trim() || m,
      providerId: 'custom',
      model: m,
      apiKey: key || undefined,
      baseUrl: url,
      contextWindow: contextWindow.value ? Number(contextWindow.value) : undefined,
    })
  } else {
    if (!model.value) {
      toast.error('请选择模型')
      return
    }
    const p = PROVIDERS[providerId.value]
    emit('save', {
      id: props.editModel?.id,
      label: label.value.trim() || `${p.name} · ${model.value}`,
      providerId: providerId.value,
      model: model.value,
      apiKey: key || undefined,
      baseUrl: p.baseUrl,
      contextWindow: contextWindow.value ? Number(contextWindow.value) : undefined,
    })
  }
  emit('close')
}
</script>

<template>
  <div v-if="open" class="ai-model-overlay" @mousedown.self="emit('close')">
    <div class="ai-model-dialog" @mousedown.stop>
      <header class="ai-model-dialog-header">
        <h2>{{ editModel ? '编辑模型' : '添加模型' }}</h2>
        <button type="button" class="ai-icon-btn" @click="emit('close')"><X :size="18" /></button>
      </header>

      <nav class="ai-model-dialog-tabs">
        <button type="button" :class="{ active: tab === 'provider' }" @click="tab = 'provider'">
          模型服务商
        </button>
        <button type="button" :class="{ active: tab === 'custom' }" @click="tab = 'custom'">
          自定义配置
        </button>
      </nav>

      <div class="ai-model-dialog-body">
        <template v-if="tab === 'provider'">
          <label class="ai-model-field">
            <span class="ai-model-label">服务商 <em>*</em></span>
            <select v-model="providerId" class="ai-settings-input">
              <option v-for="p in Object.values(PROVIDERS).filter(x => x.id !== 'custom')" :key="p.id" :value="p.id">
                {{ p.name }}
              </option>
            </select>
          </label>
          <label class="ai-model-field">
            <span class="ai-model-label">模型 <em>*</em></span>
            <select v-model="model" class="ai-settings-input">
              <option v-for="m in provider.models" :key="m" :value="m">{{ m }}</option>
            </select>
          </label>
        </template>

        <template v-else>
          <label class="ai-model-field">
            <span class="ai-model-label">API 地址 <em>*</em></span>
            <input v-model="baseUrl" class="ai-settings-input" placeholder="https://api.example.com/v1" />
          </label>
          <label class="ai-model-field">
            <span class="ai-model-label">模型名称 <em>*</em></span>
            <input v-model="customModel" class="ai-settings-input" placeholder="model-name" />
          </label>
        </template>

        <label class="ai-model-field">
          <span class="ai-model-label">API 密钥 <em v-if="!isEdit">*</em></span>
          <input
            v-model="apiKey"
            type="password"
            class="ai-settings-input"
            :placeholder="isEdit ? `已保存 ${editModel?.apiKeyMask || '****'}，留空则不修改` : '输入 API 密钥'"
            autocomplete="off"
          />
        </label>
        <p class="ai-hint px-0!">密钥经服务端 AES 加密存储，前端不可读取明文</p>

        <button type="button" class="ai-model-advanced-toggle" @click="showAdvanced = !showAdvanced">
          <component :is="showAdvanced ? ChevronDown : ChevronRight" :size="14" />
          高级配置
        </button>
        <p v-if="!showAdvanced" class="ai-hint px-0!">
          包含展示名称、上下文窗口等配置。
        </p>

        <div v-if="showAdvanced" class="ai-model-advanced">
          <label class="ai-model-field">
            <span class="ai-model-label">展示名称</span>
            <input v-model="label" class="ai-settings-input" placeholder="在列表中显示的名称" />
          </label>
          <label class="ai-model-field">
            <span class="ai-model-label">上下文窗口</span>
            <input v-model="contextWindow" type="number" class="ai-settings-input" placeholder="例如 32000" />
          </label>
        </div>
      </div>

      <footer class="ai-model-dialog-footer">
        <button type="button" class="ai-model-submit" @click="submit">
          {{ editModel ? '保存修改' : '添加模型' }}
        </button>
      </footer>
    </div>
  </div>
</template>
