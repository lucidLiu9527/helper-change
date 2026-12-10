package com.lhs.helperchange.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("build_record")
public class BuildRecord {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /** RUNNING / SUCCESS / FAILED */
    private String status;

    @Column("triggered_by")
    private String triggeredBy;

    @Column("duration_ms")
    private Long durationMs;

    @Column("log_line_count")
    private Integer logLineCount;

    @Column("error_message")
    private String errorMessage;

    @Column("log_text")
    private String logText;

    @Column(value = "started_at", onInsertValue = "now()")
    private LocalDateTime startedAt;

    @Column("finished_at")
    private LocalDateTime finishedAt;
}
