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
@Table("doc_snapshot")
public class DocSnapshot {

    @Id(keyType = KeyType.Auto)
    private Long id;

    @Column("doc_id")
    private Long docId;

    @Column("doc_title")
    private String docTitle;

    private String label;

    private String content;

    @Column("content_hash")
    private String contentHash;

    @Column("content_length")
    private Integer contentLength;

    @Column("user_name")
    private String userName;

    @Column(value = "created_at", onInsertValue = "now()")
    private LocalDateTime createdAt;

    @Column(value = "updated_at", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updatedAt;
}
