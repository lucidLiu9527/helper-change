package com.lhs.helperchange.dto;

import com.lhs.helperchange.entity.ActivityLog;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ActivityLogPageDto {

    private List<ActivityLog> items;
    private long total;
}
