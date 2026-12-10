package com.lhs.helperchange.service;

import com.lhs.helperchange.dto.AiChatRequestDto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptServiceTest {

    private final AiPromptService service = new AiPromptService(new AiSkillService());

    @Test
    void documentPromptIncludesAgentWorkRules() {
        AiChatRequestDto request = new AiChatRequestDto();
        AiChatRequestDto.AiDocContextDto doc = new AiChatRequestDto.AiDocContextDto();
        doc.setTitle("资产功能");
        doc.setSlug("asset");
        doc.setContent("# 资产功能\n\n旧内容");
        request.setContextKind("document");
        request.setDocContext(doc);

        String prompt = service.buildSystemPrompt(request);

        assertAll(
                () -> assertTrue(prompt.contains("先判断用户是要答疑、审查还是修改文档")),
                () -> assertTrue(prompt.contains("只问 1 个最关键的问题")),
                () -> assertTrue(prompt.contains("不要为了显得完整而编造")),
                () -> assertTrue(prompt.contains("输出前自检")),
                () -> assertTrue(prompt.contains("保持简洁、直接、可执行"))
        );
    }

    @Test
    void homepagePromptIncludesCursorStyleEditDiscipline() {
        AiChatRequestDto request = new AiChatRequestDto();
        request.setContextKind("homepage-file");
        AiChatRequestDto.AiHomepageContextDto homepage = new AiChatRequestDto.AiHomepageContextDto();
        homepage.setFileName("HomeHero.vue");
        homepage.setFilePath(".vitepress/theme/components/HomeHero.vue");
        homepage.setFileType("VUE");
        homepage.setContent("<template><section>Hero</section></template>");
        request.setHomepageContext(homepage);

        String prompt = service.buildSystemPrompt(request);

        assertAll(
                () -> assertTrue(prompt.contains("First identify whether the user is asking for Q&A, review, or an edit")),
                () -> assertTrue(prompt.contains("mobile layout, dark mode, accessibility, and preview runtime safety")),
                () -> assertTrue(prompt.contains("Do not introduce new dependencies")),
                () -> assertTrue(prompt.contains("Do not claim a file changed unless its full content is present")),
                () -> assertTrue(prompt.contains("one complete `<document file=\"...\" mode=\"replace\">` block per changed file"))
        );
    }
}
