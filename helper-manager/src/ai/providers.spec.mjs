import assert from 'node:assert/strict'

import { PROVIDERS } from './providers.ts'

const expectedModels = {
  deepseek: ['deepseek-v4-flash', 'deepseek-v4-pro', 'deepseek-chat', 'deepseek-reasoner'],
  glm: [
    'glm-5.2',
    'glm-5.1',
    'glm-5',
    'glm-4.7',
    'glm-4.6',
    'glm-4.5',
    'glm-4.5-air',
    'glm-4.5-flash',
    'glm-4.5-thinking',
  ],
  kimi: ['kimi-k2.7-code', 'kimi-k2.6', 'kimi-k2.5', 'kimi-k2-thinking', 'kimi-k2', 'moonshot-v1-128k'],
}

for (const [providerId, models] of Object.entries(expectedModels)) {
  for (const model of models) {
    assert(
      PROVIDERS[providerId].models.includes(model),
      `${providerId} should include ${model}`,
    )
  }
}

assert.equal(PROVIDERS.deepseek.defaultModel, 'deepseek-v4-flash')
assert.equal(PROVIDERS.glm.defaultModel, 'glm-5.2')
assert.equal(PROVIDERS.kimi.defaultModel, 'kimi-k2.7-code')

assert.deepEqual(PROVIDERS['glm-coding-plan'].models, PROVIDERS.glm.models)
assert.equal(PROVIDERS['glm-coding-plan'].defaultModel, 'glm-5.2')
assert.equal(PROVIDERS['glm-coding-plan'].baseUrl, 'https://open.bigmodel.cn/api/coding/paas/v4')
assert.notEqual(PROVIDERS['glm-coding-plan'].baseUrl, PROVIDERS.glm.baseUrl)
assert(!PROVIDERS.glm.models.some(model => /-(coding|plan)$/.test(model)))
