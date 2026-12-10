package com.lhs.helperchange.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CollaborationSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {
        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS doc_comment (
                  id BIGINT NOT NULL AUTO_INCREMENT,
                  doc_id BIGINT NOT NULL,
                  text VARCHAR(1000) NOT NULL,
                  resolved TINYINT(1) NOT NULL DEFAULT 0,
                  user_name VARCHAR(64) NOT NULL,
                  resolved_by VARCHAR(64) NULL,
                  resolved_at DATETIME NULL,
                  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                  PRIMARY KEY (id),
                  INDEX idx_doc_comment_doc (doc_id, resolved, created_at)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS doc_snapshot (
                  id BIGINT NOT NULL AUTO_INCREMENT,
                  doc_id BIGINT NOT NULL,
                  doc_title VARCHAR(255) NULL,
                  label VARCHAR(120) NOT NULL,
                  content LONGTEXT NOT NULL,
                  content_hash VARCHAR(64) NOT NULL,
                  content_length INT NOT NULL,
                  user_name VARCHAR(64) NOT NULL,
                  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                  PRIMARY KEY (id),
                  INDEX idx_doc_snapshot_doc (doc_id, created_at)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
                """);
    }
}
