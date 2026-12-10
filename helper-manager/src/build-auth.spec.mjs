import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = dirname(fileURLToPath(import.meta.url))
const read = (path) => readFileSync(join(root, path), 'utf8')
const assert = (condition, message) => {
  if (!condition) {
    console.error(`FAIL: ${message}`)
    process.exit(1)
  }
}

const buildEventSourcePattern =
  /new\s+EventSource\(\s*`\$\{getApiBase\(\)\}\/build\/events`\s*,\s*\{\s*withCredentials:\s*true\s*\}\s*\)/
const buildDownloadPattern =
  /fetch\(\s*`\$\{getApiBase\(\)\}\/build\/download`\s*,\s*\{[\s\S]*credentials:\s*['"]include['"][\s\S]*\}\s*\)/

for (const file of ['components/CategoryTree.vue', 'components/HomepageSidebar.vue']) {
  const source = read(file)
  assert(buildEventSourcePattern.test(source), `${file} should open build SSE with credentials`)
  assert(buildDownloadPattern.test(source), `${file} should download build zip with credentials`)
}

console.log('build auth contract ok')
