package com.lhs.helperchange.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 构建历史表自愈建表，仿 {@link CollaborationSchemaInitializer}。
 */
@Component
@RequiredArgsConstructor
public class BuildSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS build_record (
                  id BIGINT NOT NULL AUTO_INCREMENT,
                  status VARCHAR(20) NOT NULL COMMENT 'RUNNING / SUCCESS / FAILED',
                  triggered_by VARCHAR(64) NULL COMMENT '触发人（登录用户名）',
                  duration_ms BIGINT NULL COMMENT '耗时（毫秒）',
                  log_line_count INT NULL COMMENT '日志行数',
                  error_message VARCHAR(500) NULL COMMENT '失败摘要',
                  log_text MEDIUMTEXT NULL COMMENT '完整构建输出',
                  started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
                  finished_at DATETIME NULL COMMENT '结束时间',
                  PRIMARY KEY (id),
                  INDEX idx_build_record_started (started_at)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);
    }
}
