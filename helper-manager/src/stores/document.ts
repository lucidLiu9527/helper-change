import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Category, Document } from '@/types'
import {
  fetchCategories as apiFetchCategories,
  fetchDocuments as apiFetchDocuments,
  fetchDocument as apiFetchDocument,
  saveDocument as apiSaveDocument,
  createDocument as apiCreateDocument,
  deleteDocument as apiDeleteDocument,
  publishDocument as apiPublishDocument,
  createCategory as apiCreateCategory,
  updateCategory as apiUpdateCategory,
  deleteCategory as apiDeleteCategory,
} from '@/api/document'

export const useDocStore = defineStore('doc', () => {
  const categories = ref<Category[]>([])
  const docsMap = ref<Record<string, Document[]>>({})
  const currentDoc = ref<Document | null>(null)
  const currentCat = ref<Category | null>(null)
  const loading = ref(false)
  const unsaved = ref(false)
  const pendingImageCount = ref(0)

  const hasUnsavedWork = computed(() => unsaved.value || pendingImageCount.value > 0)

  async function fetchCategories() {
    const json = await apiFetchCategories()
    if (json.code === 200) {
      categories.value = json.data.sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
    }
  }

  async function fetchDocuments(code: string) {
    const json = await apiFetchDocuments(code)
    if (json.code === 200) {
      docsMap.value = { ...docsMap.value, [code]: json.data }
    }
  }

  function getDocuments(code: string): Document[] {
    return docsMap.value[code] || []
  }

  async function fetchDocument(code: string, slug: string) {
    if (currentDoc.value?.slug === slug && currentCat.value?.code === code && !hasUnsavedWork.value) {
      return
    }
    loading.value = true
    try {
      const json = await apiFetchDocument(code, slug)
      if (json.code === 200) {
        currentDoc.value = json.data
      }
    } finally {
      loading.value = false
    }
  }

  async function saveDocument(asDraft = true) {
    if (!currentDoc.value) return
    const { id, title, content, slug, sortOrder, frontmatter } = currentDoc.value
    const status = asDraft ? 'DRAFT' : (currentDoc.value.status ?? 'DRAFT')
    const json = await apiSaveDocument(id, { title, content, slug, sortOrder, status, frontmatter })
    if (json.code === 200) {
      currentDoc.value = json.data
    }
    return json
  }

  async function publishDocument() {
    if (!currentDoc.value) return
    const { id, title, content, slug, sortOrder, frontmatter } = currentDoc.value
    const json = await apiPublishDocument(id, { title, content, slug, sortOrder, frontmatter })
    if (json.code === 200) {
      currentDoc.value = json.data
    }
    return json
  }

  async function createCategory(data: { name: string; code: string }) {
    const json = await apiCreateCategory({ ...data, sortOrder: categories.value.length })
    if (json.code === 200) {
      await fetchCategories()
    }
    return json
  }

  async function updateCategory(id: number, data: Partial<Category>) {
    const json = await apiUpdateCategory(id, data)
    if (json.code === 200) {
      await fetchCategories()
    }
    return json
  }

  async function deleteCategory(id: number) {
    const json = await apiDeleteCategory(id)
    if (json.code === 200) {
      docsMap.value = {}
      currentDoc.value = null
      currentCat.value = null
      await fetchCategories()
    }
    return json
  }

  async function createDocument(categoryId: number, data: { title: string; slug: string; content: string }) {
    const json = await apiCreateDocument({ categoryId, ...data })
    if (json.code === 200 && currentCat.value) {
      docsMap.value = { ...docsMap.value, [currentCat.value.code]: [] }
      await fetchDocuments(currentCat.value.code)
    }
    return json
  }

  async function deleteDocument(id: number) {
    const json = await apiDeleteDocument(id)
    if (json.code === 200 && currentCat.value) {
      currentDoc.value = null
      await fetchDocuments(currentCat.value.code)
    }
    return json
  }

  return {
    categories, docsMap, currentDoc, currentCat, loading,
    unsaved, pendingImageCount, hasUnsavedWork,
    fetchCategories, fetchDocuments, getDocuments, fetchDocument, saveDocument, publishDocument,
    createCategory, updateCategory, deleteCategory,
    createDocument, deleteDocument
  }
})
