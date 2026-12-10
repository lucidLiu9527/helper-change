import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'

const read = path => readFileSync(new URL(path, import.meta.url), 'utf8')

const documentPrompts = read('./systemPrompt.ts')
const homepagePrompts = read('./homepagePrompt.ts')

assert(
  documentPrompts.includes('先判断用户是要答疑、审查还是修改文档') &&
    documentPrompts.includes('只问 1 个最关键的问题') &&
    documentPrompts.includes('不要为了显得完整而编造'),
  'document prompts should encode concise agent work rules',
)

assert(
  documentPrompts.includes('<helper-reply>') &&
    documentPrompts.includes('输出前自检'),
  'document prompts should remind models to self-check the XML envelope',
)

assert(
  homepagePrompts.includes('First identify whether the user is asking for Q&A, review, or an edit') &&
    homepagePrompts.includes('mobile layout, dark mode, accessibility, and preview runtime safety'),
  'homepage prompts should encode review-before-edit discipline',
)

assert(
  homepagePrompts.includes('one complete \\`<document file="..." mode="replace">\\` block per changed file') &&
    homepagePrompts.includes('Do not claim a file changed unless its full content is present'),
  'homepage prompts should enforce complete multi-file document blocks',
)

assert(
  homepagePrompts.includes('Do not introduce new dependencies'),
  'homepage prompts should keep changes inside existing project dependencies',
)
