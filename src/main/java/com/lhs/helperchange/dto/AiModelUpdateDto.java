package com.lhs.helperchange.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiModelUpdateDto {

    @Size(max = 128)
    private String label;

    @Pattern(regexp = "deepseek|glm|glm-coding-plan|kimi|custom")
    private String providerId;

    @Size(max = 128)
    private String model;

    @Size(max = 512)
    private String baseUrl;

    /** 留空表示不修改已保存的密钥 */
    @Size(max = 512)
    private String apiKey;

    private Integer contextWindow;
}
