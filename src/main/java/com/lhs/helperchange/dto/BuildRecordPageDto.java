package com.lhs.helperchange.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class BuildRecordPageDto {

    private List<BuildRecordSummaryVo> items;
    private long total;
}
