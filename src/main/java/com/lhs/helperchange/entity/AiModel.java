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
@Table("ai_model")
public class AiModel {

    @Id(keyType = KeyType.Auto)
    private Long id;

    private String label;

    @Column("provider_id")
    private String providerId;

    private String model;

    @Column("base_url")
    private String baseUrl;

    @Column("api_key_cipher")
    private String apiKeyCipher;

    @Column("api_key_mask")
    private String apiKeyMask;

    @Column("context_window")
    private Integer contextWindow;

    @Column("sort_order")
    private Integer sortOrder;

    @Column(value = "created_at", onInsertValue = "now()")
    private LocalDateTime createdAt;

    @Column(value = "updated_at", onInsertValue = "now()", onUpdateValue = "now()")
    private LocalDateTime updatedAt;
}
