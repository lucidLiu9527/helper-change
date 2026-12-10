import assert from 'node:assert/strict'

import { buildReplyViewSections, getApplicableDocuments, parseAiReply } from './parseReply.ts'

const reply = `<helper-reply>
<explanation>更新多个首页文件。</explanation>
<document file="custom.css" mode="replace">
body { color: red; }
</document>
<document file="HomeHero.vue" mode="replace">
<template><main>Hero</main></template>
</document>
</helper-reply>`

const parsed = parseAiReply(reply)

assert.equal(parsed?.explanation, '更新多个首页文件。')
assert.equal(parsed?.documents?.length, 2)
assert.equal(parsed?.documents?.[0]?.file, 'custom.css')
assert.equal(parsed?.documents?.[0]?.content, 'body { color: red; }')
assert.equal(parsed?.documents?.[1]?.file, 'HomeHero.vue')
assert.equal(parsed?.document?.file, 'custom.css')

const sections = buildReplyViewSections(reply)
assert.equal(sections.filter(section => section.type === 'document').length, 2)
assert.equal(sections.find(section => section.file === 'HomeHero.vue')?.markdown, '<template><main>Hero</main></template>')

const streamingReply = `<helper-reply>
<explanation>先修改样式。</explanation>
<document file="custom.css" mode="replace">
body { color: blue; }`

const streamingSections = buildReplyViewSections(streamingReply)
assert.equal(streamingSections.filter(section => section.type === 'document').length, 1)
assert.equal(streamingSections.find(section => section.file === 'custom.css')?.markdown, 'body { color: blue; }')
assert.equal(getApplicableDocuments(streamingReply).length, 0)

const fencedReply = `已按文件拆分：

### .vitepress/theme/custom.css
\`\`\`css
body { color: green; }
\`\`\`

### .vitepress/theme/components/HomeHero.vue
\`\`\`vue
<template><main>Hero</main></template>
\`\`\``

const fencedParsed = parseAiReply(fencedReply)
assert.equal(fencedParsed?.documents?.length, 2)
assert.equal(fencedParsed?.documents?.[0]?.file, '.vitepress/theme/custom.css')
assert.equal(fencedParsed?.documents?.[1]?.file, '.vitepress/theme/components/HomeHero.vue')
