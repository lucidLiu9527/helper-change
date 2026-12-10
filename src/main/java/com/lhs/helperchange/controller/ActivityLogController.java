package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.ActivityLogCreateDto;
import com.lhs.helperchange.dto.ActivityLogPageDto;
import com.lhs.helperchange.entity.ActivityLog;
import com.lhs.helperchange.service.ActivityLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "活动记录", description = "协作活动日志")
@RestController
@RequestMapping("/api/activity-logs")
@RequiredArgsConstructor
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    @Operation(summary = "分页查询活动记录")
    @GetMapping
    public Result<ActivityLogPageDto> list(
            @Parameter(description = "每页条数，默认 30，最大 200") @RequestParam(defaultValue = "30") int limit,
            @Parameter(description = "偏移量，默认 0") @RequestParam(defaultValue = "0") int offset) {
        return Result.ok(activityLogService.list(limit, offset));
    }

    @Operation(summary = "新增活动记录")
    @PostMapping
    public Result<ActivityLog> create(@Valid @RequestBody ActivityLogCreateDto dto) {
        return Result.ok(activityLogService.create(dto));
    }
}
