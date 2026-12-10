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
@Table("doc_comment")
public class DocComment {

    @Id(keyType = KeyType.Auto)
    private Long id;

    @Column("doc_id")
    private Long docId;

    private String text;

    @Builder.Default
    private Boolean resolved = false;

    @Column("user_name")
    private String userName;

    @Column("resolved_by")
    private String resolvedBy;

    @Column("resolved_at")
    private LocalDateTime resolvedAt;

    @Column(value = "created_at", onInsertValue = "now()")
    private LocalDateTime createdAt;

    @Column(value = "updated_at", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updatedAt;
}
