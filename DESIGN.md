---
name: Helper Manager
description: 帮助文档管理后台 — Supabase 克制双色 UI
colors:
  primary: "#3ecf8e"
  primary-dark: "#24b47e"
  primary-link: "#00c573"
  primary-bg: "rgba(62, 207, 142, 0.12)"
  secondary: "#171717"
  secondary-dark: "#0f0f0f"
  secondary-bg: "#f5f5f5"
  neutral-bg: "#fafafa"
  neutral-surface: "#ffffff"
  neutral-border: "#e5e5e5"
  ink: "#171717"
  ink-muted: "#898989"
typography:
  body:
    fontFamily: "Source Sans 3, system-ui, sans-serif"
    fontSize: "14px"
    lineHeight: 1.6
rounded:
  sm: "6px"
  md: "8px"
  lg: "12px"
  pill: "9999px"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "#171717"
    rounded: "{rounded.pill}"
  button-secondary:
    backgroundColor: "{colors.secondary}"
    textColor: "#fafafa"
    rounded: "{rounded.md}"
---

## Overview

参照 Supabase 设计：翠绿色 (#3ecf8e) 作品牌标识，炭灰 (#171717) 作辅色，中性灰承担界面主体。

## Colors

仅两套色相 + 中性灰。绿色用于链接、主 CTA、选中边框；禁止第三 accent 色。

## Typography

Source Sans 3，14px 正文。深度靠边框层级，不靠阴影。

## Do's and Don'ts

- Do：绿色 sparingly；主按钮 pill 形
- Don't：渐变、多色 glow、大面积绿色背景
