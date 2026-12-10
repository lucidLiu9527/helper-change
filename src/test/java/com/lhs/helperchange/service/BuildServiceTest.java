package com.lhs.helperchange.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 BuildService.runCommand 会把子进程的逐行输出回传给 onLine 回调。
 * 构建日志正是靠这条链路实时推给前端，所以这里用一条稳定可复现的命令守护它。
 *
 * <p>选用 {@code java -version}：JVM 测试里 java 必在 PATH 上、退出码 0，
 * 且其输出走 stderr，经 {@code redirectErrorStream(true)} 合并后可被 stdout 读取。</p>
 */
class BuildServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void runCommandStreamsOutputLinesToConsumer() throws Exception {
        // buildRecordService 传 null：被测的 runCommand 不依赖它（仅 runBuild 落库时用）
        BuildService service = new BuildService(null);
        List<String> lines = new ArrayList<>();

        service.runCommand(tempDir, lines::add, "java", "-version");

        assertFalse(lines.isEmpty(), "java -version 应至少输出一行");
        assertTrue(
                lines.stream().anyMatch(line -> line.contains("version")),
                "输出中应包含版本信息行，实际收到：" + lines
        );
    }
}
