package com.lhs.helperchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DocCommentCreateDto {

    @NotBlank
    @Size(max = 1000)
    private String text;

    @NotBlank
    @Size(max = 64)
    private String userName;
}
