package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.AiSkillVo;
import com.lhs.helperchange.service.AiSkillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "AI Skills", description = "服务端加载的领域知识")
@RestController
@RequestMapping("/api/ai/skills")
@RequiredArgsConstructor
public class AiSkillController {

    private final AiSkillService aiSkillService;

    @Operation(summary = "获取 Skills 列表")
    @GetMapping
    public Result<List<AiSkillVo>> list() {
        return Result.ok(aiSkillService.listSkillNames());
    }
}
