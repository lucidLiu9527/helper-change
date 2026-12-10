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
@Table("homepage_document")
public class HomepageDocument {

    @Id(keyType = KeyType.Auto)
    private Long id;

    private String title;

    private String slug;

    @Column("file_path")
    private String filePath;

    private String content;

    @Builder.Default
    private String status = "PUBLISHED";

    @Column("sort_order")
    private Integer sortOrder;

    @Column(value = "created_at", onInsertValue = "now()")
    private LocalDateTime createdAt;

    @Column(value = "updated_at", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updatedAt;
}
