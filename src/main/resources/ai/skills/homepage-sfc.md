# 首屏预览与 SFC 加载

## 预览机制

管理端 `HomepagePreview` 使用 vue3-sfc-loader：

1. 读取 `store.files` 中所有模板文件内容
2. 将 HomeHero / HomeFeatures / HomeFooter 组装为虚拟入口 `__entry__.vue`
3. 注入 `custom.css`（作用域化）
4. debounce 600ms 后重新编译

## 修改影响

- 改 HomeHero.vue → Hero 区域立即受影响
- 改 custom.css → 全局主题受影响
- 改 index.md → 若预览入口未引用，可能不影响实时预览

## JS/TS 扩展（预留）

后续可在 `<script setup>` 中使用 TypeScript；避免 `import` 未注册模块。交互逻辑保持轻量，复杂状态用 `ref`/`computed`。
