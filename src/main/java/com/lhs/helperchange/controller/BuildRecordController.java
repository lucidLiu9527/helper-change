package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.BuildRecordPageDto;
import com.lhs.helperchange.entity.BuildRecord;
import com.lhs.helperchange.service.BuildRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "构建历史", description = "历史构建记录与完整日志")
@RestController
@RequestMapping("/api/build/records")
@RequiredArgsConstructor
public class BuildRecordController {

    private final BuildRecordService buildRecordService;

    @Operation(summary = "分页查询构建历史（不含完整日志）")
    @GetMapping
    public Result<BuildRecordPageDto> list(
            @Parameter(description = "每页条数，默认 20，最大 200") @RequestParam(defaultValue = "20") int limit,
            @Parameter(description = "偏移量，默认 0") @RequestParam(defaultValue = "0") int offset) {
        return Result.ok(buildRecordService.list(limit, offset));
    }

    @Operation(summary = "获取构建详情（含完整日志）")
    @GetMapping("/{id}")
    public Result<BuildRecord> getById(@Parameter(description = "构建记录ID") @PathVariable Long id) {
        return Result.ok(buildRecordService.getById(id));
    }
}
