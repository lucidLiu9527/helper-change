import type { Component } from 'vue'
import {
  PenLine, Save, Rocket, Bot, Camera, MessageSquare, Sparkles,
} from 'lucide-vue-next'
import type { ActivityType } from '@/types'

export const ACTIVITY_ICONS: Record<ActivityType, Component> = {
  edit: PenLine,
  save: Save,
  publish: Rocket,
  ai: Bot,
  snapshot: Camera,
  comment: MessageSquare,
  apply: Sparkles,
}

export const ACTIVITY_ICON_COLORS: Record<ActivityType, string> = {
  edit: 'var(--color-text-muted)',
  save: '#d97706',
  publish: 'var(--color-primary)',
  ai: '#6366f1',
  snapshot: '#0ea5e9',
  comment: '#8b5cf6',
  apply: '#f59e0b',
}
