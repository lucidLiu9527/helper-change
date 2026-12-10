import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { HomepageDocument, HomepageFile, SiteSetting } from '@/types'
import {
  fetchHomepageFiles as apiFetchFiles,
  fetchHomepageFile as apiFetchFile,
  createHomepageFile as apiCreateFile,
  updateHomepageFile as apiUpdateFile,
  deleteHomepageFile as apiDeleteFile,
  fetchHomepageDocuments as apiFetchDocs,
  fetchHomepageDocument as apiFetchDoc,
  createHomepageDocument as apiCreateDoc,
  updateHomepageDocument as apiUpdateDoc,
  deleteHomepageDocument as apiDeleteDoc,
  fetchSiteSettings as apiFetchSettings,
  updateSiteSettings as apiUpdateSettings,
} from '@/api/homepage'

export const useHomepageStore = defineStore('homepage', () => {
  const files = ref<HomepageFile[]>([])
  const documents = ref<HomepageDocument[]>([])
  const settings = ref<SiteSetting[]>([])
  const currentFile = ref<HomepageFile | null>(null)
  const currentDoc = ref<HomepageDocument | null>(null)
  const showSettings = ref(false)
  const loading = ref(false)
  const unsaved = ref(false)

  async function fetchFiles() {
    const json = await apiFetchFiles()
    if (json.code === 200) {
      files.value = json.data
    }
  }

  async function fetchFile(id: number) {
    loading.value = true
    const json = await apiFetchFile(id)
    if (json.code === 200) {
      currentFile.value = json.data
    }
    loading.value = false
  }

  async function createFile(data: Partial<HomepageFile>) {
    const json = await apiCreateFile(data)
    if (json.code === 200) {
      await fetchFiles()
    }
    return json
  }

  async function updateFile(id: number, data: Partial<HomepageFile>) {
    const json = await apiUpdateFile(id, data)
    if (json.code === 200) {
      currentFile.value = json.data
      const index = files.value.findIndex(file => file.id === id)
      if (index >= 0) files.value[index] = json.data
    }
    return json
  }

  async function deleteFile(id: number) {
    const json = await apiDeleteFile(id)
    if (json.code === 200) {
      if (currentFile.value?.id === id) currentFile.value = null
      await fetchFiles()
    }
    return json
  }

  async function fetchDocuments() {
    const json = await apiFetchDocs()
    if (json.code === 200) {
      documents.value = json.data
    }
  }

  async function fetchDocument(slug: string) {
    loading.value = true
    const json = await apiFetchDoc(slug)
    if (json.code === 200) {
      currentDoc.value = json.data
    }
    loading.value = false
  }

  async function createDocument(data: Partial<HomepageDocument>) {
    const json = await apiCreateDoc(data)
    if (json.code === 200) {
      await fetchDocuments()
    }
    return json
  }

  async function updateDocument(id: number, data: Partial<HomepageDocument>) {
    const json = await apiUpdateDoc(id, data)
    if (json.code === 200) {
      currentDoc.value = json.data
      const index = documents.value.findIndex(doc => doc.id === id)
      if (index >= 0) documents.value[index] = json.data
    }
    return json
  }

  async function deleteDocument(id: number) {
    const json = await apiDeleteDoc(id)
    if (json.code === 200) {
      if (currentDoc.value?.id === id) currentDoc.value = null
      await fetchDocuments()
    }
    return json
  }

  async function fetchSettings() {
    const json = await apiFetchSettings()
    if (json.code === 200) {
      settings.value = json.data
    }
  }

  async function saveSettings(data: Record<string, string>) {
    const json = await apiUpdateSettings(data)
    if (json.code === 200) {
      await fetchSettings()
    }
    return json
  }

  return {
    files, documents, settings, currentFile, currentDoc, showSettings, loading, unsaved,
    fetchFiles, fetchFile, createFile, updateFile, deleteFile,
    fetchDocuments, fetchDocument, createDocument, updateDocument, deleteDocument,
    fetchSettings, saveSettings,
  }
})
