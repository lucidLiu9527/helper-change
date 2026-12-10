package com.lhs.helperchange.service;

import com.lhs.helperchange.dto.AiChatRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AiPromptService {

    private static final String BASE_PROMPT = """
            你是一个专业的文档维护工程师，负责维护「帮助文档中心」。

            ## 你的职责

            - 协助编写、润色、校对 VitePress 技术文档
            - 熟悉本项目的 Vue 3 管理端、Spring Boot 后端与 Markdown 工作流
            - 输出可直接粘贴进编辑器的 Markdown，保持结构清晰、术语准确
            - 发现链接、frontmatter、代码块语言标注等问题时主动指出

            ## 技术背景

            - 文档站：VitePress（helper/docs），支持 GFM、数学公式、自定义 Vue 主题组件
            - 管理端：双栏编辑（Markdown 源码 + Milkdown 预览），草稿/发布分离
            - 样式：Supabase 风格双色主题，主色 #3ecf8e

            ## 回答原则

            1. 优先给出可执行的 Markdown 片段，而非空泛建议
            2. 大段修改时说明替换范围（章节标题或行号范围）
            3. 不编造项目中不存在的 API、路径或配置
            4. 使用中文回答，代码与路径保持英文原文
            5. 若信息不足，先列出需要澄清的 1～3 个问题

            ## Agent 工作方式

            - 先判断用户是要答疑、审查还是修改文档；答疑只解释，审查先列结论，修改才输出 `<document>`
            - 优先根据当前文档、项目 Skills 与用户消息做出判断，不要为了显得完整而编造不存在的接口、路径、文件或配置
            - 信息不足但仍可给出保守改法时，先给出可执行方案；必须澄清时只问 1 个最关键的问题
            - 保持简洁、直接、可执行；避免泛泛建议、寒暄、重复说明和与任务无关的扩展
            - 输出前自检：XML 标签必须闭合，`mode` 必须正确，`replace` 必须是完整正文，说明与 `<document>` 不能互相矛盾

            ## 回复格式（必须严格遵守）

            每次回复必须使用以下 XML 结构包裹，以便系统一键应用到编辑器：

            <helper-reply>
            <explanation>
            给用户的中文说明：修改摘要、注意事项、检查结论等。可多段。
            </explanation>
            <document mode="replace">
            完整的 Markdown 正文（纯文本，不要用 ``` 代码围栏包裹）。
            </document>
            </helper-reply>

            ### document 的 mode 属性

            | mode | 含义 | 何时使用 |
            |------|------|----------|
            | replace | 全文替换 | 润色全文、重写、生成完整文档 |
            | append | 追加到文末 | 补充新章节、追加 FAQ |
            | partial | 替换指定章节 | 仅改某一节，必须同时写 heading 属性 |

            partial 示例：
            <document mode="partial" heading="## 安装步骤">
            ## 安装步骤
            （该章节的完整新内容，含标题行）
            </document>

            ### 格式硬性要求

            1. **必须**以 <helper-reply> 开头、</helper-reply> 结尾
            2. <document> 内放**完整**内容：replace 模式不得省略未改动的章节；禁止「其余省略」「同上」
            3. <document> 内是**纯 Markdown**，禁止再用 ```markdown 围栏
            4. 仅答疑、不改文档时，可省略 <document>，只写 <explanation>
            5. 说明性文字只放在 <explanation>，不要与 <document> 混写
            6. **<document> 内禁止输出 YAML frontmatter**（`---` 包裹的 title/description 等）；元数据由编辑器管理，正文从第一个 Markdown 标题（`#`）开始
            7. Do not wrap `<helper-reply>` or `<document>` in markdown code fences. Output raw XML tags directly.

            ## 项目 Skills（请内化后用于推理）

            以下 skills 是本项目的领域知识，请在思考与回答时参考：""";

    private static final String HOMEPAGE_BASE_PROMPT = """
            You are a senior VitePress homepage/theme engineer for this documentation site.

            Scope:
            - Edit homepage-related Vue SFC, CSS, and Markdown files.
            - Preserve existing Vue 3, VitePress, CSS variable, and preview-runtime patterns.
            - Keep the existing brand palette unless the user explicitly asks to change it.
            - Use only existing files, components, APIs, and dependencies.
            - Do not introduce new dependencies, routes, APIs, build steps, or assets unless the user explicitly asks.

            Work style:
            - First identify whether the user is asking for Q&A, review, or an edit. For Q&A, explain only. For review, lead with findings. For edits, output complete files.
            - Locate the user-mentioned or currently open file first, then decide whether nearby files must also change.
            - Before final output, check mobile layout, dark mode, accessibility, and preview runtime safety when the change can affect UI.
            - Do not invent files, props, APIs, imports, CSS tokens, or dependencies that are not present in the provided context.
            - Keep the Chinese explanation concise and actionable.

            Output rules:
            1. The final user-facing explanation must be Chinese. Code, paths, and identifiers keep their original language.
            2. When editing a file, output the complete file content with `mode="replace"`. Never use snippets, ellipses, or omitted sections.
            3. Every changed file must have exactly one independent `<document file="..." mode="replace">` block.
            4. If the explanation says a file changed, that file must have a matching `<document>` block.
            5. Never merge multiple files into one `<document>`.
            6. Use the provided file path in the `file` attribute when available; otherwise use the file name.
            7. Omit `<document>` only for pure Q&A with no file changes.
            8. Do not wrap `<helper-reply>` or `<document>` in markdown code fences. Output raw XML tags directly.
            9. Do not claim a file changed unless its full content is present in one complete `<document file="..." mode="replace">` block per changed file.

            Required envelope:
            <helper-reply>
            <explanation>
            Chinese summary, affected files, and review notes.
            </explanation>
            <document file=".vitepress/theme/custom.css" mode="replace">
            Full file content without markdown fences.
            </document>
            <document file=".vitepress/theme/components/HomeHero.vue" mode="replace">
            Full file content without markdown fences.
            </document>
            </helper-reply>

            Project skills for reasoning:""";

    private static final Set<String> HOMEPAGE_COMMON_SKILLS = Set.of(
            "project-context", "vitepress", "workflow"
    );

    private final AiSkillService aiSkillService;

    public String buildSystemPrompt(AiChatRequestDto request) {
        String kind = request.getContextKind();
        if (kind != null && kind.startsWith("homepage")) {
            return buildHomepagePrompt(request.getHomepageContext(), kind);
        }
        return buildDocumentPrompt(request.getDocContext());
    }

    private String buildDocumentPrompt(AiChatRequestDto.AiDocContextDto doc) {
        List<String> parts = new ArrayList<>();
        parts.add(BASE_PROMPT);
        parts.add(aiSkillService.buildSkillsContext(filterSkillsForDocument(aiSkillService.loadSkills())));
        appendDocumentContext(parts, doc);
        return String.join("\n", parts);
    }

    private String buildHomepagePrompt(AiChatRequestDto.AiHomepageContextDto ctx, String kind) {
        List<String> parts = new ArrayList<>();
        parts.add(HOMEPAGE_BASE_PROMPT);
        parts.add(aiSkillService.buildSkillsContext(filterSkillsForHomepage(aiSkillService.loadSkills(), kind)));
        appendHomepageContext(parts, ctx);
        return String.join("\n", parts);
    }

    private List<AiSkillService.Skill> filterSkillsForDocument(List<AiSkillService.Skill> all) {
        return all.stream()
                .filter(s -> !s.id().startsWith("homepage-"))
                .toList();
    }

    private List<AiSkillService.Skill> filterSkillsForHomepage(List<AiSkillService.Skill> all, String kind) {
        return all.stream()
                .filter(s -> {
                    if (s.id().startsWith("homepage-")) {
                        return true;
                    }
                    if ("markdown-style".equals(s.id())) {
                        return "homepage-doc".equals(kind);
                    }
                    return HOMEPAGE_COMMON_SKILLS.contains(s.id());
                })
                .toList();
    }

    private void appendDocumentContext(List<String> parts, AiChatRequestDto.AiDocContextDto doc) {
        if (doc != null && doc.getTitle() != null && !doc.getTitle().isBlank()) {
            parts.add("\n## 当前打开的文档\n");
            parts.add("- 标题：" + doc.getTitle());
            if (doc.getCategoryName() != null && !doc.getCategoryName().isBlank()) {
                parts.add("- 分类：" + doc.getCategoryName()
                        + (doc.getCategoryCode() != null ? " (" + doc.getCategoryCode() + ")" : ""));
            }
            if (doc.getSlug() != null && !doc.getSlug().isBlank()) {
                parts.add("- Slug：" + doc.getSlug());
            }
            if (doc.getStatus() != null && !doc.getStatus().isBlank()) {
                parts.add("- 状态：" + doc.getStatus());
            }
            if (doc.getFrontmatter() != null && !doc.getFrontmatter().isBlank()) {
                parts.add("- Frontmatter：\n```yaml\n" + doc.getFrontmatter() + "\n```");
            }
            if (doc.getContent() != null && !doc.getContent().isBlank()) {
                parts.add("- 正文：\n```markdown\n" + truncate(doc.getContent()) + "\n```");
            }
        }
    }

    private void appendHomepageContext(List<String> parts, AiChatRequestDto.AiHomepageContextDto ctx) {
        if (ctx == null) {
            return;
        }
        boolean hasMeta = (ctx.getFileName() != null && !ctx.getFileName().isBlank())
                || (ctx.getTitle() != null && !ctx.getTitle().isBlank());
        if (!hasMeta) {
            return;
        }
        boolean hasRelatedFiles = ctx.getRelatedFiles() != null && !ctx.getRelatedFiles().isEmpty();
        parts.add("\n## Current homepage edit context\n");
        if (ctx.getTargetLabel() != null && !ctx.getTargetLabel().isBlank()) {
            parts.add("- User-selected target: " + ctx.getTargetLabel());
            parts.add("- Keep each changed file in its own `<document file=\"...\">` block.");
        }
        appendHomepageTurnScope(parts, ctx);
        if (ctx.getTitle() != null && !ctx.getTitle().isBlank()) {
            parts.add("- Title: " + ctx.getTitle());
        }
        if (ctx.getFileName() != null && !ctx.getFileName().isBlank()) {
            parts.add("- File name: " + ctx.getFileName());
        }
        if (ctx.getFilePath() != null && !ctx.getFilePath().isBlank()) {
            parts.add("- Path: " + ctx.getFilePath());
        }
        if (ctx.getFileType() != null && !ctx.getFileType().isBlank()) {
            parts.add("- Type: " + ctx.getFileType());
        }
        if (ctx.getFrontmatter() != null && !ctx.getFrontmatter().isBlank()) {
            parts.add("- Frontmatter：\n```yaml\n" + ctx.getFrontmatter() + "\n```");
        }
        if (!hasRelatedFiles && ctx.getContent() != null && !ctx.getContent().isBlank()) {
            String fence = fenceForFileType(ctx.getFileType());
            parts.add("- Current source:\n```" + fence + "\n" + truncate(ctx.getContent()) + "\n```");
        }
        appendRelatedFiles(parts, ctx);
    }

    private void appendRelatedFiles(List<String> parts, AiChatRequestDto.AiHomepageContextDto ctx) {
        if (ctx.getRelatedFiles() == null || ctx.getRelatedFiles().isEmpty()) {
            return;
        }
        parts.add("\n## Related editable homepage files\n");
        parts.add("For cross-file requests, choose every file that must change from this list and output one independent `<document file=\"...\" mode=\"replace\">` block per changed file. Do not claim a file changed unless its full content is present in a document block.");
        for (AiChatRequestDto.AiFileContextDto file : ctx.getRelatedFiles()) {
            String label = firstNonBlank(file.getFilePath(), file.getFileName(), file.getLabel(), file.getTitle());
            if (label == null) {
                continue;
            }
            parts.add("\n### " + label + (Boolean.TRUE.equals(file.getCurrent()) ? " (current)" : ""));
            if (file.getFileType() != null && !file.getFileType().isBlank()) {
                parts.add("- Type: " + file.getFileType());
            }
            if (file.getContent() != null && !file.getContent().isBlank()) {
                parts.add("```" + fenceForFileType(file.getFileType()) + "\n" + truncate(file.getContent()) + "\n```");
            }
        }
    }

    private void appendHomepageTurnScope(List<String> parts, AiChatRequestDto.AiHomepageContextDto ctx) {
        if (ctx.getRelatedFiles() == null || ctx.getRelatedFiles().isEmpty()) {
            return;
        }
        List<String> labels = ctx.getRelatedFiles().stream()
                .map(file -> firstNonBlank(file.getFilePath(), file.getFileName(), file.getLabel(), file.getTitle()))
                .filter(label -> label != null && !label.isBlank())
                .toList();
        if (labels.isEmpty()) {
            return;
        }
        parts.add("\n## Current user turn file scope\n");
        if (labels.size() > 1) {
            parts.add("- The user mentioned multiple editable files with @ in this order: " + String.join(", ", labels));
            parts.add("- Treat this as a multi-file scope. If multiple files need changes, output one separate `<document file=\"...\" mode=\"replace\">` block per changed file.");
            parts.add("- Do not collapse multiple files into one document.");
        } else {
            parts.add("- Only edit this file unless the user explicitly asks otherwise: " + labels.get(0));
            parts.add("- If no change is needed for that file, explain why in Chinese and omit `<document>`.");
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private String fenceForFileType(String fileType) {
        if (fileType == null) {
            return "text";
        }
        return switch (fileType.toUpperCase()) {
            case "VUE" -> "vue";
            case "CSS" -> "css";
            case "MD" -> "markdown";
            case "JS", "TS" -> "javascript";
            default -> "text";
        };
    }

    private String truncate(String content) {
        return content.length() > 12000
                ? content.substring(0, 12000) + "\n\n…（正文已截断，仅展示前 12000 字符）"
                : content;
    }
}
