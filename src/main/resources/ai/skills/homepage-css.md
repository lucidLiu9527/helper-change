# 首屏 CSS 与主题变量

## 文件位置

- `custom.css`：VitePress 主题扩展，全局变量与覆盖
- 组件内 `<style scoped>`：单组件样式

## 品牌色

- 主色：`#3ecf8e`（Supabase 绿）
- 与 `--vp-c-brand-1`、`--vp-c-brand-2` 保持一致

## 暗色模式

使用 VitePress 暗色变量或 `.dark` 选择器，避免仅写浅色样式。

## 预览注意

管理端预览会注入 scoped 后的 custom.css；修改全局变量后需检查 HomeHero 等组件 contrast。
