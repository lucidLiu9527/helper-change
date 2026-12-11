package com.lhs.helperchange.controller;

import com.lhs.helperchange.service.BuildService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

/**
 * 托管最近一次 docs:build 产物，供管理端「站点预览」打开。
 * VitePress base 为 /helper/，因此必须挂在该前缀下。
 */
@RestController
@RequiredArgsConstructor
public class SitePreviewController {

    private final BuildService buildService;

    @GetMapping({"/helper", "/helper/"})
    public ResponseEntity<Resource> index() {
        return serveRelative("");
    }

    @GetMapping("/helper/**")
    public ResponseEntity<Resource> serve(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath() == null ? "" : request.getContextPath();
        String prefix = contextPath + "/helper/";
        String relative = uri.startsWith(prefix) ? uri.substring(prefix.length()) : "";
        return serveRelative(relative);
    }

    private ResponseEntity<Resource> serveRelative(String relative) {
        // 预览服务由管理端显式开关，关闭时不对外暴露构建产物
        if (!buildService.isPreviewEnabled()) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.TEXT_PLAIN_VALUE)
                    .build();
        }
        Path dist = buildService.getLastBuildDist();
        if (dist == null || !Files.isDirectory(dist)) {
            return ResponseEntity.notFound().build();
        }

        String decoded = relative == null ? "" : relative;
        int q = decoded.indexOf('?');
        if (q >= 0) decoded = decoded.substring(0, q);
        while (decoded.startsWith("/")) decoded = decoded.substring(1);

        Path target = resolvePreviewFile(dist, decoded);
        if (target == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(target);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        boolean html = MediaType.TEXT_HTML.includes(mediaType)
                || target.getFileName().toString().endsWith(".html");

        CacheControl cache = html
                ? CacheControl.noStore()
                : CacheControl.maxAge(Duration.ofDays(7)).cachePublic();

        long version = Optional.ofNullable(buildService.getPreviewVersion()).orElse(0L);

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, cache.getHeaderValue())
                .header("X-Preview-Version", String.valueOf(version))
                .contentType(mediaType)
                .body(resource);
    }

    static Path resolvePreviewFile(Path dist, String relative) {
        Path root = dist.toAbsolutePath().normalize();
        if (relative == null || relative.isBlank()) {
            Path index = root.resolve("index.html");
            return Files.isRegularFile(index) ? index : null;
        }

        Path direct = root.resolve(relative).normalize();
        if (!direct.startsWith(root)) return null;
        if (Files.isRegularFile(direct)) return direct;

        Path asHtml = root.resolve(relative + ".html").normalize();
        if (asHtml.startsWith(root) && Files.isRegularFile(asHtml)) return asHtml;

        Path asIndex = root.resolve(relative).resolve("index.html").normalize();
        if (asIndex.startsWith(root) && Files.isRegularFile(asIndex)) return asIndex;

        return null;
    }
}
