package com.lhs.helperchange.dto;

import lombok.Data;

@Data
public class AiModelVo {

    private Long id;
    private String label;
    private String providerId;
    private String model;
    private String baseUrl;
    private Integer contextWindow;
    private Integer sortOrder;
    private String apiKeyMask;
    private boolean hasApiKey;
}
