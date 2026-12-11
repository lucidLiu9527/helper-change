package com.lhs.helperchange.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class BuildService {

    private final BuildRecordService buildRecordService;

    @Value("${helper.project.path:helper}")
    private String helperPath;

    @Value("${helper.build.timeout-seconds:600}")
    private int buildTimeoutSeconds = 600;

    private final ExecutorService buildExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "build-thread");
        t.setDaemon(true);
        return t;
    });

    private volatile Path lastBuildDist = null;
    private volatile Long previewVersion = null;
    private final AtomicBoolean building = new AtomicBoolean(false);
    /** 预览服务开关：关闭时 /helper/** 不再对外提供构建产物 */
    private final AtomicBoolean previewEnabled = new AtomicBoolean(false);

    public boolean isPreviewEnabled() {
        return previewEnabled.get();
    }

    public void setPreviewEnabled(boolean enabled) {
        previewEnabled.set(enabled);
    }

    public boolean isBuilding() {
        return building.get();
    }

    public Long getPreviewVersion() {
        return previewVersion;
    }

    public SseEmitter startBuild() {
        if (!building.compareAndSet(false, true)) {
            SseEmitter emitter = new SseEmitter();
            try {
                emitter.send(SseEmitter.event().name("error").data("构建正在进行中"));
            } catch (IOException ignored) {
            }
            emitter.complete();
            return emitter;
        }

        // 新一次构建会使上一版预览失效（产物目录被覆盖，version 递增）
        lastBuildDist = null;
        previewVersion = null;
        Long recordId = buildRecordService.start(currentUser()).getId();
        SseEmitter emitter = new SseEmitter(buildTimeoutSeconds * 1000L);

        buildExecutor.submit(() -> runBuild(emitter, recordId));

        emitter.onCompletion(() -> building.set(false));
        emitter.onTimeout(() -> building.set(false));
        emitter.onError(e -> building.set(false));

        return emitter;
    }

    private void runBuild(SseEmitter emitter, Long recordId) {
        StringBuilder logBuffer = new StringBuilder();
        int[] lineCount = {0};
        long startedAt = System.currentTimeMillis();
        Consumer<String> onLine = line -> {
            sendEvent(emitter, "log", 0, line);
            logBuffer.append(line).append('\n');
            lineCount[0]++;
        };
        boolean success = false;
        String errorMessage = null;
        try {
            Path projectDir = Paths.get(helperPath).toAbsolutePath().normalize();
            Path distDir = projectDir.resolve("docs/.vitepress/dist");

            sendEvent(emitter, "progress", 5, "开始构建...");

            try {
                sendEvent(emitter, "progress", 15, "执行 docs:build...");
                runCommand(projectDir, onLine, "pnpm", "run", "docs:build");
            } catch (RuntimeException e) {
                sendEvent(emitter, "progress", 20, "构建失败，安装依赖后重试...");
                runCommand(projectDir, onLine, "pnpm", "install");
                sendEvent(emitter, "progress", 35, "重新执行 docs:build...");
                runCommand(projectDir, onLine, "pnpm", "run", "docs:build");
            }

            sendEvent(emitter, "progress", 80, "构建完成，验证输出...");

            if (!Files.exists(distDir) || !Files.isDirectory(distDir)) {
                throw new RuntimeException("构建失败: dist 目录不存在");
            }

            lastBuildDist = distDir;
            previewVersion = System.currentTimeMillis();
            sendEvent(emitter, "progress", 90, "准备预览...");
            sendDone(emitter, previewVersion);
            emitter.complete();
            success = true;
        } catch (Exception e) {
            log.error("构建失败", e);
            errorMessage = "构建失败: " + e.getMessage();
            sendEvent(emitter, "error", 0, errorMessage);
            emitter.complete();
        } finally {
            building.set(false);
            persistRecord(recordId, success, lineCount[0], startedAt, logBuffer, errorMessage);
        }
    }

    private void persistRecord(Long recordId, boolean success, int lineCount, long startedAt,
                               StringBuilder logBuffer, String errorMessage) {
        if (recordId == null) {
            return;
        }
        try {
            long durationMs = System.currentTimeMillis() - startedAt;
            if (success) {
                buildRecordService.markSuccess(recordId, lineCount, durationMs, logBuffer.toString());
            } else {
                buildRecordService.markFailed(recordId, lineCount, durationMs, logBuffer.toString(), errorMessage);
            }
            buildRecordService.prune();
        } catch (Exception e) {
            log.warn("构建记录落库失败", e);
        }
    }

    private String currentUser() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null && !auth.getName().isBlank()) {
                return auth.getName();
            }
        } catch (Exception ignored) {
        }
        return "系统";
    }

    public Path getLastBuildDist() {
        if (lastBuildDist != null && Files.isDirectory(lastBuildDist)) {
            return lastBuildDist;
        }
        // 回退：后端重启或由命令行执行的构建也会更新同一 dist 目录，保证预览仍可用
        Path fallback = Paths.get(helperPath).toAbsolutePath().normalize()
                .resolve("docs/.vitepress/dist");
        return Files.isDirectory(fallback) ? fallback : null;
    }

    private void sendDone(SseEmitter emitter, long version) {
        try {
            emitter.send(SseEmitter.event()
                    .name("done")
                    .data("{\"progress\":100,\"message\":\"构建成功\",\"version\":" + version + "}", MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            log.warn("发送SSE事件失败", e);
        }
    }

    private void sendEvent(SseEmitter emitter, String name, int progress, String message) {
        try {
            String escaped = (message == null ? "" : message)
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\r", "\\r")
                    .replace("\n", "\\n");
            emitter.send(SseEmitter.event()
                    .name(name)
                    .data("{\"progress\":" + progress + ",\"message\":\"" + escaped + "\"}", MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            log.warn("发送SSE事件失败", e);
        }
    }

    void runCommand(Path workDir, Consumer<String> onLine, String... cmd) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>(List.of(cmd));
        if (isWindows()) {
            String executable = command.get(0);
            if ("pnpm".equals(executable)) {
                command.set(0, "pnpm.cmd");
            }
        }

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(true);
        pb.environment().put("API_BASE", "http://localhost:8080");

        Process process = pb.start();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("  {}", line);
                if (onLine != null) {
                    onLine.accept(line);
                }
            }
        }

        boolean finished = process.waitFor(buildTimeoutSeconds, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new RuntimeException("命令超时: " + String.join(" ", cmd));
        }

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            throw new RuntimeException("命令失败: " + String.join(" ", cmd) + " exit=" + exitCode);
        }
        log.info("命令完成: {} exit=0", cmd[0]);
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
