package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.util.FileUploadValidator;
import com.lhs.helperchange.util.PathSafety;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

@Tag(name = "公共资源", description = "站点公共静态资源管理(public目录)")
@Slf4j
@RestController
@RequiredArgsConstructor
public class PublicAssetController {

    @Value("${helper.project.path:helper}")
    private String projectPath;

    private final FileUploadValidator fileUploadValidator;

    private Path getPublicDir() {
        return Paths.get(projectPath).toAbsolutePath().resolve("docs").resolve("public");
    }

    @Operation(summary = "列出public目录下的所有文件")
    @GetMapping("/api/public-assets")
    public Result<List<String>> listFiles() {
        Path publicDir = getPublicDir();
        if (!Files.isDirectory(publicDir)) return Result.ok(List.of());
        try (Stream<Path> stream = Files.walk(publicDir)) {
            List<String> files = stream
                    .filter(Files::isRegularFile)
                    .map(p -> publicDir.relativize(p).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
            return Result.ok(files);
        } catch (IOException e) {
            log.warn("列出public目录文件失败", e);
            return Result.ok(List.of());
        }
    }

    @Operation(summary = "上传文件到public目录")
    @PostMapping("/api/public-assets/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "subDir", required = false, defaultValue = "") String subDir) {
        if (file.isEmpty()) return Result.<String>fail().message("文件不能为空");
        fileUploadValidator.validate(file);

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        try {
            originalName = Paths.get(originalName).getFileName().toString();
        } catch (InvalidPathException e) {
            originalName = "file";
        }
        originalName = originalName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (originalName.isBlank() || ".".equals(originalName) || "..".equals(originalName)) {
            originalName = "file";
        }

        try {
            Path targetDir = getPublicDir();
            if (subDir != null && !subDir.isBlank()) {
                targetDir = PathSafety.safeResolve(getPublicDir(), subDir.replace('\\', '/'));
            }
            Files.createDirectories(targetDir);
            Path filePath = PathSafety.safeResolve(targetDir, originalName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            String relativePath = getPublicDir().relativize(filePath).toString().replace('\\', '/');
            log.info("[PublicAsset] 上传文件: {}", relativePath);
            return Result.ok(relativePath);
        } catch (IOException e) {
            log.error("上传公共资源失败: {}", originalName, e);
            return Result.<String>fail().message("上传失败: " + e.getMessage());
        }
    }

    @Operation(summary = "删除public目录下的文件")
    @DeleteMapping("/api/public-assets")
    public Result<Void> delete(@RequestParam("path") String relativePath) {
        // Sanitize: prevent path traversal
        relativePath = relativePath.replace("..", "");
        if (relativePath.isBlank()) return Result.<Void>fail().message("路径不能为空");

        try {
            Path filePath = getPublicDir().resolve(relativePath).normalize();
            Path publicDir = getPublicDir().normalize();
            if (!filePath.startsWith(publicDir)) {
                return Result.<Void>fail().message("非法路径");
            }
            boolean deleted = Files.deleteIfExists(filePath);
            if (deleted) {
                log.info("[PublicAsset] 删除文件: {}", relativePath);
            }
            return Result.ok();
        } catch (IOException e) {
            log.warn("删除公共资源失败: {}", relativePath, e);
            return Result.<Void>fail().message("删除失败");
        }
    }
}
