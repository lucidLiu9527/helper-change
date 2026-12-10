package com.lhs.helperchange.service;

import com.lhs.helperchange.dto.AiSkillVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AiSkillService {

    private static final Map<String, String> SKILL_NAMES = Map.ofEntries(
            Map.entry("project-context", "项目上下文"),
            Map.entry("vitepress", "VitePress 规范"),
            Map.entry("markdown-style", "Markdown 写作"),
            Map.entry("workflow", "维护工作流"),
            Map.entry("homepage-vue", "首屏 Vue 组件"),
            Map.entry("homepage-css", "首屏 CSS 主题"),
            Map.entry("homepage-sfc", "首屏预览加载")
    );

    public record Skill(String id, String name, String content) {}

    public List<AiSkillVo> listSkillNames() {
        return loadSkills().stream()
                .map(s -> new AiSkillVo(s.id(), s.name()))
                .toList();
    }

    public List<Skill> loadSkills() {
        List<Skill> skills = new ArrayList<>();
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver()
                    .getResources("classpath:ai/skills/*.md");
            for (Resource resource : resources) {
                String filename = resource.getFilename();
                if (filename == null || !filename.endsWith(".md")) {
                    continue;
                }
                String id = filename.substring(0, filename.length() - 3);
                String content = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8).trim();
                String name = SKILL_NAMES.getOrDefault(id, id);
                skills.add(new Skill(id, name, content));
            }
        } catch (Exception e) {
            log.warn("加载 AI skills 失败", e);
        }
        skills.sort(Comparator.comparing(Skill::id));
        return skills;
    }

    public String buildSkillsContext(List<Skill> skills) {
        if (skills.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < skills.size(); i++) {
            Skill skill = skills.get(i);
            if (i > 0) {
                sb.append("\n\n---\n\n");
            }
            sb.append("## Skill: ").append(skill.name()).append("\n\n").append(skill.content());
        }
        return sb.toString();
    }
}
