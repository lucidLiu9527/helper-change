package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.AiModelCreateDto;
import com.lhs.helperchange.dto.AiModelUpdateDto;
import com.lhs.helperchange.dto.AiModelVo;
import com.lhs.helperchange.service.AiModelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "AI 模型", description = "大模型配置（密钥加密存储于服务端）")
@RestController
@RequestMapping("/api/ai/models")
@RequiredArgsConstructor
public class AiModelController {

    private final AiModelService aiModelService;

    @Operation(summary = "获取已配置模型列表")
    @GetMapping
    public Result<List<AiModelVo>> list() {
        return Result.ok(aiModelService.listAll());
    }

    @Operation(summary = "添加模型")
    @PostMapping
    public Result<AiModelVo> create(@Valid @RequestBody AiModelCreateDto dto) {
        return Result.ok(aiModelService.create(dto));
    }

    @Operation(summary = "更新模型")
    @PutMapping("/{id}")
    public Result<AiModelVo> update(@PathVariable Long id, @Valid @RequestBody AiModelUpdateDto dto) {
        return Result.ok(aiModelService.update(id, dto));
    }

    @Operation(summary = "删除模型")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        aiModelService.delete(id);
        return Result.ok();
    }
}
