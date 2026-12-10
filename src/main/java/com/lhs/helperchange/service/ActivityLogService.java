package com.lhs.helperchange.service;

import com.lhs.helperchange.dto.ActivityLogCreateDto;
import com.lhs.helperchange.dto.ActivityLogPageDto;
import com.lhs.helperchange.entity.ActivityLog;
import com.lhs.helperchange.mapper.ActivityLogMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogMapper activityLogMapper;

    public ActivityLog create(ActivityLogCreateDto dto) {
        ActivityLog log = ActivityLog.builder()
                .type(dto.getType())
                .summary(dto.getSummary())
                .userName(dto.getUserName())
                .docId(dto.getDocId())
                .docTitle(dto.getDocTitle())
                .build();
        activityLogMapper.insert(log);
        return log;
    }

    public ActivityLogPageDto list(int limit, int offset) {
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        int safeOffset = Math.max(offset, 0);

        QueryWrapper query = QueryWrapper.create()
                .orderBy("created_at", false)
                .orderBy("id", false);

        Page<ActivityLog> page = activityLogMapper.paginate(
                Page.of(safeOffset / safeLimit + 1, safeLimit),
                query);

        return new ActivityLogPageDto(page.getRecords(), page.getTotalRow());
    }
}
