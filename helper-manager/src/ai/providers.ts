export type ProviderId = 'deepseek' | 'glm' | 'glm-coding-plan' | 'kimi' | 'custom'

export interface ProviderConfig {
  id: ProviderId
  name: string
  baseUrl: string
  models: string[]
  defaultModel: string
  docsUrl?: string
}

const GLM_MODELS = [
  'glm-5.2',
  'glm-5.1',
  'glm-5',
  'glm-4.7',
  'glm-4.6',
  'glm-4.5',
  'glm-4.5-air',
  'glm-4.5-flash',
  'glm-4.5-thinking',
  'glm-4-flash',
  'glm-4-plus',
  'glm-4',
  'glm-4-long',
]

export const PROVIDERS: Record<ProviderId, ProviderConfig> = {
  deepseek: {
    id: 'deepseek',
    name: 'DeepSeek',
    baseUrl: 'https://api.deepseek.com/v1',
    models: ['deepseek-v4-flash', 'deepseek-v4-pro', 'deepseek-chat', 'deepseek-reasoner'],
    defaultModel: 'deepseek-v4-flash',
    docsUrl: 'https://platform.deepseek.com/api_keys',
  },
  glm: {
    id: 'glm',
    name: '智谱 GLM',
    baseUrl: 'https://open.bigmodel.cn/api/paas/v4',
    models: GLM_MODELS,
    defaultModel: 'glm-5.2',
    docsUrl: 'https://open.bigmodel.cn/usercenter/apikeys',
  },
  'glm-coding-plan': {
    id: 'glm-coding-plan',
    name: '智谱 GLM Coding Plan',
    baseUrl: 'https://open.bigmodel.cn/api/coding/paas/v4',
    models: GLM_MODELS,
    defaultModel: 'glm-5.2',
    docsUrl: 'https://open.bigmodel.cn/usercenter/apikeys',
  },
  kimi: {
    id: 'kimi',
    name: 'Kimi (Moonshot)',
    baseUrl: 'https://api.moonshot.cn/v1',
    models: [
      'kimi-k2.7-code',
      'kimi-k2.6',
      'kimi-k2.5',
      'kimi-k2-thinking',
      'kimi-k2',
      'kimi-latest',
      'moonshot-v1-8k',
      'moonshot-v1-32k',
      'moonshot-v1-128k',
    ],
    defaultModel: 'kimi-k2.7-code',
    docsUrl: 'https://platform.moonshot.cn/console/api-keys',
  },
  custom: {
    id: 'custom',
    name: '自定义 OpenAI 兼容',
    baseUrl: '',
    models: [],
    defaultModel: '',
  },
}

export const STORAGE_KEYS = {
  provider: 'helper-ai-provider',
  model: 'helper-ai-model',
  keys: 'helper-ai-keys',
  sidebarOpen: 'helper-ai-sidebar-open',
  displayName: 'helper-collab-display-name',
} as const
