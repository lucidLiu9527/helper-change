package com.lhs.helperchange.controller;

import com.lhs.helperchange.config.BuildTriggerGuard;
import com.lhs.helperchange.service.BuildService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Tag(name = "构建打包", description = "文档站点构建与下载")
@RestController
@RequiredArgsConstructor
public class BuildController {

    private final BuildService buildService;
    private final BuildTriggerGuard buildTriggerGuard;

    @Operation(summary = "构建站点（SSE推送进度）")
    @GetMapping(value = "/api/build/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter buildEvents(HttpServletRequest request) {
        buildTriggerGuard.assertSameOrigin(request);
        return buildService.startBuild();
    }

    @Operation(summary = "下载最近一次构建的ZIP包")
    @GetMapping("/api/build/download")
    public ResponseEntity<StreamingResponseBody> download() throws IOException {
        Path distDir = buildService.getLastBuildDist();
        if (distDir == null || !Files.exists(distDir)) {
            return ResponseEntity.notFound().build();
        }

        StreamingResponseBody body = outputStream -> {
            try (ZipOutputStream zos = new ZipOutputStream(outputStream)) {
                Files.walk(distDir).filter(Files::isRegularFile).forEach(file -> {
                    String entry = distDir.relativize(file).toString().replace("\\", "/");
                    try {
                        zos.putNextEntry(new ZipEntry(entry));
                        Files.copy(file, zos);
                        zos.closeEntry();
                    } catch (IOException e) {
                        throw new RuntimeException("压缩失败: " + file, e);
                    }
                });
                zos.finish();
            }
        };

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"helper-docs.zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(body);
    }

    @Operation(summary = "查询预览服务状态")
    @GetMapping("/api/preview/status")
    public com.lhs.helperchange.common.result.Result<java.util.Map<String, Boolean>> previewStatus() {
        return com.lhs.helperchange.common.result.Result.ok(
                java.util.Map.of("enabled", buildService.isPreviewEnabled()));
    }

    @Operation(summary = "开启或关闭预览服务")
    @org.springframework.web.bind.annotation.PostMapping("/api/preview/status")
    public com.lhs.helperchange.common.result.Result<java.util.Map<String, Boolean>> setPreviewStatus(
            @org.springframework.web.bind.annotation.RequestBody java.util.Map<String, Boolean> body) {
        buildService.setPreviewEnabled(Boolean.TRUE.equals(body.get("enabled")));
        return com.lhs.helperchange.common.result.Result.ok(
                java.util.Map.of("enabled", buildService.isPreviewEnabled()));
    }

    @Operation(summary = "最近一次预览构建信息")
    @GetMapping("/api/build/preview")
    public ResponseEntity<?> previewInfo() {
        Path distDir = buildService.getLastBuildDist();
        Long version = buildService.getPreviewVersion();
        if (distDir == null || version == null || !Files.exists(distDir)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(java.util.Map.of(
                "ready", true,
                "version", version,
                "basePath", "/helper/"
        ));
    }
}
