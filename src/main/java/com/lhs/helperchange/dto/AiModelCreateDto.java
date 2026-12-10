package com.lhs.helperchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiModelCreateDto {

    @NotBlank
    @Size(max = 128)
    private String label;

    @NotBlank
    @Pattern(regexp = "deepseek|glm|glm-coding-plan|kimi|custom")
    private String providerId;

    @NotBlank
    @Size(max = 128)
    private String model;

    @NotBlank
    @Size(max = 512)
    private String baseUrl;

    @NotBlank
    @Size(max = 512)
    private String apiKey;

    private Integer contextWindow;
}
