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
@Table("document_asset")
public class DocumentAsset {

    @Id(keyType = KeyType.Auto)
    private Long id;

    @Column("document_id")
    private Long documentId;

    @Column("asset_type")
    private String assetType;

    @Column("file_name")
    private String fileName;

    private String url;

    @Column("alt_text")
    private String altText;

    @Column("file_size")
    private Long fileSize;

    @Column("sort_order")
    private Integer sortOrder;

    @Column(value = "created_at", onInsertValue = "now()")
    private LocalDateTime createdAt;

    @Column(value = "updated_at", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updatedAt;
}
