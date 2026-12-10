package com.lhs.helperchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DocCommentResolveDto {

    @NotNull
    private Boolean resolved;

    @NotBlank
    @Size(max = 64)
    private String userName;
}
