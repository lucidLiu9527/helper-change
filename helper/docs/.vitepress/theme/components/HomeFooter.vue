<script setup>
import { withBase } from 'vitepress'
import linksData from '../../../footer/links.json'

// 静态分组骨架：link 为 '#' 的条目是设计占位；
// 站点同步后，links.json 中同分类（code）的真实文档会整体替换该分组的占位项
const STATIC_GROUPS = [
  { code: 'docs', text: '文档', items: [
    { text: '快速上手', link: '/guide/quick-start/introduction' },
    { text: '常见问题 (FAQ)', link: '/guide/faq/faq' }
  ] },
  { code: 'about', text: '关于', items: [
    { text: '更新日志', link: '#' },
    { text: '团队介绍', link: '#' },
    { text: '联系我们', link: '#' }
  ] },
  { code: 'resources', text: '资源', items: [
    { text: 'API 参考', link: '#' },
    { text: '组件库', link: '#' },
    { text: '设计规范', link: '#' }
  ] },
  { code: 'products', text: '相关产品', items: [
    { text: '移动端 App', link: '#' },
    { text: '桌面客户端', link: '#' },
    { text: '数据大屏', link: '#' }
  ] },
  { code: 'help', text: '帮助', items: [
    { text: '技术支持', link: '#' },
    { text: '提交工单', link: '#' },
    { text: '系统状态', link: '#' }
  ] },
  { code: 'legal', text: '协议', items: [
    { text: '服务条款', link: '/footer/legal/terms-of-service' },
    { text: '隐私政策', link: '/footer/legal/privacy-policy' }
  ] }
]

// 合并动态数据：同 code 覆盖静态占位，未知 code 追加为新分组
const byCode = Object.fromEntries(STATIC_GROUPS.map(g => [g.code, g]))
const extra = []
for (const g of Array.isArray(linksData) ? linksData : []) {
  if (!g || !Array.isArray(g.items) || g.items.length === 0) continue
  const target = byCode[g.code]
  if (target) target.items = g.items
  else extra.push({ code: g.code, text: g.text, items: g.items })
}
const groups = [...STATIC_GROUPS, ...extra].filter(g => g.items.length > 0)

// 每列最多 2 个分组，自动分配到 footer-grid
const columns = []
for (let i = 0; i < groups.length; i += 2) {
  columns.push(groups.slice(i, i + 2))
}
</script>

<template>
  <footer class="home-footer">
    <div class="footer-container">
      <div class="footer-grid">
        <div class="footer-column" v-for="(col, ci) in columns" :key="ci">
          <div class="footer-group" v-for="group in col" :key="group.text">
            <h4 class="footer-title">{{ group.text }}</h4>
            <ul class="footer-list">
              <li v-for="item in group.items" :key="item.text + item.link">
                <a :href="withBase(item.link)">{{ item.text }}</a>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>
    <div class="footer-bottom">
      <div class="copyright">
        <p>版权声明</p>
        <p>Copyright © 2026 帮助文档中心. 保留所有权利。</p>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.home-footer { background-color: var(--color-bg); border-top: 1px solid var(--color-border); padding-top: 64px; margin-top: 64px; }
.footer-container { max-width: 1200px; margin: 0 auto; padding: 0 24px; }
.footer-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 32px; padding-bottom: 64px; }
.footer-column { display: flex; flex-direction: column; gap: 32px; }
.footer-group { display: flex; flex-direction: column; }
.footer-title { font-size: 14px; font-weight: 600; color: var(--color-text); margin: 0 0 16px; }
.footer-list { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 12px; }
.footer-list a { font-size: 14px; color: var(--color-text-secondary); text-decoration: none; transition: color 0.2s ease; display: inline-flex; align-items: center; }
.footer-list a:hover { color: var(--color-primary); }
.footer-bottom { border-top: 1px solid var(--color-border); padding: 32px 24px; background-color: var(--color-surface-alt); }
.copyright { max-width: 1200px; margin: 0 auto; text-align: center; }
.copyright p { margin: 0; font-size: 13px; color: var(--color-text-secondary); line-height: 1.6; }
.copyright p:first-child { font-weight: 600; margin-bottom: 4px; }
</style>
