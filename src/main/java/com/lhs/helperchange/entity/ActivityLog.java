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
@Table("activity_log")
public class ActivityLog {

    @Id(keyType = KeyType.Auto)
    private Long id;

    private String type;

    private String summary;

    @Column("user_name")
    private String userName;

    @Column("doc_id")
    private Long docId;

    @Column("doc_title")
    private String docTitle;

    @Column(value = "created_at", onInsertValue = "now()")
    private LocalDateTime createdAt;
}
