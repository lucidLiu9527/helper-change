package com.lhs.helperchange.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncDocumentDto {

    private String title;
    private String slug;
    private String content;
    private String frontmatter;
    private Integer sortOrder;
}
