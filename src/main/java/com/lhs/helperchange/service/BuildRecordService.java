package com.lhs.helperchange.service;

import com.lhs.helperchange.dto.BuildRecordPageDto;
import com.lhs.helperchange.dto.BuildRecordSummaryVo;
import com.lhs.helperchange.entity.BuildRecord;
import com.lhs.helperchange.mapper.BuildRecordMapper;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 构建历史落库与查询。落库由 {@link BuildService} 在构建生命周期内驱动：
 * start → RUNNING，构建结束 markSuccess/markFailed，并按 {@code helper.build.history-keep} 裁剪旧记录。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BuildRecordService {

    private static final int ERROR_MESSAGE_MAX = 500;

    private final BuildRecordMapper buildRecordMapper;

    @Value("${helper.build.history-keep:50}")
    private int historyKeep;

    public BuildRecord start(String triggeredBy) {
        BuildRecord record = BuildRecord.builder()
                .status("RUNNING")
                .triggeredBy(triggeredBy)
                .build();
        buildRecordMapper.insert(record);
        return record;
    }

    public void markSuccess(Long id, int lineCount, long durationMs, String logText) {
        BuildRecord record = buildRecordMapper.selectOneById(id);
        if (record == null) {
            return;
        }
        record.setStatus("SUCCESS");
        record.setLogLineCount(lineCount);
        record.setDurationMs(durationMs);
        record.setLogText(logText);
        record.setFinishedAt(LocalDateTime.now());
        buildRecordMapper.update(record);
    }

    public void markFailed(Long id, int lineCount, long durationMs, String logText, String errorMessage) {
        BuildRecord record = buildRecordMapper.selectOneById(id);
        if (record == null) {
            return;
        }
        record.setStatus("FAILED");
        record.setLogLineCount(lineCount);
        record.setDurationMs(durationMs);
        record.setLogText(logText);
        record.setErrorMessage(truncate(errorMessage, ERROR_MESSAGE_MAX));
        record.setFinishedAt(LocalDateTime.now());
        buildRecordMapper.update(record);
    }

    public BuildRecordPageDto list(int limit, int offset) {
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        int safeOffset = Math.max(offset, 0);

        QueryWrapper query = QueryWrapper.create()
                .orderBy("started_at", false)
                .orderBy("id", false);

        Page<BuildRecord> page = buildRecordMapper.paginate(
                Page.of(safeOffset / safeLimit + 1, safeLimit), query);

        List<BuildRecordSummaryVo> items = page.getRecords().stream()
                .map(BuildRecordService::toSummary)
                .toList();
        return new BuildRecordPageDto(items, page.getTotalRow());
    }

    public BuildRecord getById(Long id) {
        return buildRecordMapper.selectOneById(id);
    }

    /** 保留最近 historyKeep 条，删除更旧的（仿 CollaborationService 的快照裁剪）。 */
    public void prune() {
        if (historyKeep <= 0) {
            return;
        }
        List<BuildRecord> all = buildRecordMapper.selectListByQuery(
                QueryWrapper.create()
                        .orderBy("started_at", false)
                        .orderBy("id", false));
        if (all.size() <= historyKeep) {
            return;
        }
        all.stream()
                .skip(historyKeep)
                .map(BuildRecord::getId)
                .forEach(buildRecordMapper::deleteById);
    }

    private static BuildRecordSummaryVo toSummary(BuildRecord r) {
        return BuildRecordSummaryVo.builder()
                .id(r.getId())
                .status(r.getStatus())
                .triggeredBy(r.getTriggeredBy())
                .durationMs(r.getDurationMs())
                .logLineCount(r.getLogLineCount())
                .errorMessage(r.getErrorMessage())
                .startedAt(r.getStartedAt())
                .finishedAt(r.getFinishedAt())
                .build();
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
