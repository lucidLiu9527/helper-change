import { existsSync, readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = dirname(dirname(fileURLToPath(import.meta.url)))
const read = (path) => readFileSync(join(root, path), 'utf8')
const assert = (condition, message) => {
  if (!condition) {
    console.error(`FAIL: ${message}`)
    process.exit(1)
  }
}

const store = read('stores/collaboration.ts')
const apiPath = join(root, 'api/collaboration.ts')
const apiExists = existsSync(apiPath)
const api = apiExists ? read('api/collaboration.ts') : ''

assert(apiExists, 'collaboration API module should exist')
assert(api.includes('fetchDocComments') && api.includes('/comments'), 'API should expose comment endpoints')
assert(api.includes('fetchDocSnapshots') && api.includes('/snapshots'), 'API should expose snapshot endpoints')
assert(store.includes("from '@/api/collaboration'"), 'store should import collaboration API functions')
assert(store.includes('collaborationLoading') && store.includes('collaborationSyncing'), 'store should expose loading and syncing state')
assert(store.includes('collaborationError'), 'store should expose sync error state')
assert(store.includes('loadForDoc'), 'store should load comments and snapshots by document id')
assert(store.includes('CACHE_COMMENTS_KEY') && store.includes('CACHE_SNAPSHOTS_KEY'), 'store should keep local cache keys for fallback')
assert(!store.includes("const comments = ref<DocComment[]>(load(COMMENTS_KEY, []))"), 'comments should not be initialized as primary localStorage state')
assert(!store.includes("const snapshots = ref<DocSnapshot[]>(load(SNAPSHOTS_KEY, []))"), 'snapshots should not be initialized as primary localStorage state')

console.log('collaboration persistence contract ok')
