package com.lhs.helperchange.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentSummaryDto {

    private Long id;
    private String title;
    private String slug;
    private Integer sortOrder;
    private String status;
}
