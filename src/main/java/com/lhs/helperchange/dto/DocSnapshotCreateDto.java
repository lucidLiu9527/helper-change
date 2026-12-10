package com.lhs.helperchange.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DocSnapshotCreateDto {

    @Size(max = 120)
    private String label;

    @Size(max = 255)
    private String docTitle;

    @NotNull
    private String content;

    @Size(max = 64)
    private String userName;
}
