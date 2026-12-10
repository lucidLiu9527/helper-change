package com.lhs.helperchange.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncCategoryDto {

    private String code;
    private String name;
    private Integer sortOrder;
    private List<SyncDocumentDto> documents;
}
