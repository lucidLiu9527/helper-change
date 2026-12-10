package com.lhs.helperchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ActivityLogCreateDto {

    @NotBlank
    @Pattern(regexp = "edit|save|publish|ai|snapshot|comment|apply")
    private String type;

    @NotBlank
    @Size(max = 500)
    private String summary;

    @NotBlank
    @Size(max = 64)
    private String userName;

    private Long docId;

    @Size(max = 255)
    private String docTitle;
}
