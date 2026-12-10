const modules = import.meta.glob('./*.md', { query: '?raw', import: 'default', eager: true }) as Record<string, string>

export interface Skill {
  id: string
  name: string
  content: string
}

const SKILL_NAMES: Record<string, string> = {
  'project-context': '项目上下文',
  'vitepress': 'VitePress 规范',
  'markdown-style': 'Markdown 写作',
  'workflow': '维护工作流',
  'homepage-vue': '首屏 Vue 组件',
  'homepage-css': '首屏 CSS 主题',
  'homepage-sfc': '首屏预览加载',
}

export function loadSkills(): Skill[] {
  return Object.entries(modules).map(([path, content]) => {
    const id = path.replace('./', '').replace('.md', '')
    return {
      id,
      name: SKILL_NAMES[id] ?? id,
      content: content.trim(),
    }
  })
}

export function buildSkillsContext(skills: Skill[]): string {
  if (!skills.length) return ''
  return skills
    .map(s => `## Skill: ${s.name}\n\n${s.content}`)
    .join('\n\n---\n\n')
}
