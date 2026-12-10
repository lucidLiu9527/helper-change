package com.lhs.helperchange.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 构建历史列表项：不含完整日志（logText），列表保持轻量。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BuildRecordSummaryVo {

    private Long id;
    private String status;
    private String triggeredBy;
    private Long durationMs;
    private Integer logLineCount;
    private String errorMessage;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
}
