package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.entity.HomepageDocument;
import com.lhs.helperchange.entity.HomepageFile;
import com.lhs.helperchange.entity.SiteSetting;
import com.lhs.helperchange.service.HomepageDocumentService;
import com.lhs.helperchange.service.HomepageFileService;
import com.lhs.helperchange.service.SiteSettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "首屏管理", description = "首页模板文件与首屏文档管理")
@RestController
@RequiredArgsConstructor
public class HomepageController {

    private final HomepageFileService homepageFileService;
    private final HomepageDocumentService homepageDocumentService;
    private final SiteSettingService siteSettingService;

    // ==================== 模板文件 ====================

    @Operation(summary = "获取所有首屏模板文件")
    @GetMapping("/api/homepage/files")
    public Result<List<HomepageFile>> listFiles() {
        return Result.ok(homepageFileService.list());
    }

    @Operation(summary = "根据ID获取模板文件")
    @GetMapping("/api/homepage/files/{id}")
    public Result<HomepageFile> getFile(@Parameter(description = "文件ID") @PathVariable Long id) {
        return Result.ok(homepageFileService.getById(id));
    }

    @Operation(summary = "新增模板文件")
    @PostMapping("/api/homepage/files")
    public Result<HomepageFile> createFile(@RequestBody HomepageFile file) {
        return Result.ok(homepageFileService.create(file));
    }

    @Operation(summary = "修改模板文件")
    @PutMapping("/api/homepage/files/{id}")
    public Result<HomepageFile> updateFile(@Parameter(description = "文件ID") @PathVariable Long id,
                                           @RequestBody HomepageFile file) {
        return Result.ok(homepageFileService.update(id, file));
    }

    @Operation(summary = "删除模板文件")
    @DeleteMapping("/api/homepage/files/{id}")
    public Result<Void> deleteFile(@Parameter(description = "文件ID") @PathVariable Long id) {
        homepageFileService.delete(id);
        return Result.ok();
    }

    // ==================== 首屏文档 ====================

    @Operation(summary = "获取所有首屏文档（未登录仅返回已发布）")
    @GetMapping("/api/homepage/documents")
    public Result<List<HomepageDocument>> listDocuments(Authentication authentication) {
        return Result.ok(isAuthenticated(authentication)
                ? homepageDocumentService.list()
                : homepageDocumentService.listPublished());
    }

    @Operation(summary = "根据slug获取首屏文档（未登录仅可读已发布）")
    @GetMapping("/api/homepage/documents/{slug}")
    public Result<HomepageDocument> getDocumentBySlug(@Parameter(description = "文档标识") @PathVariable String slug,
                                                      Authentication authentication) {
        return Result.ok(isAuthenticated(authentication)
                ? homepageDocumentService.getBySlug(slug)
                : homepageDocumentService.getPublishedBySlug(slug));
    }

    /** 匿名访问时 Spring Security 设置的是 AnonymousAuthenticationToken，不算已登录 */
    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    @Operation(summary = "新增首屏文档")
    @PostMapping("/api/homepage/documents")
    public Result<HomepageDocument> createDocument(@RequestBody HomepageDocument doc) {
        return Result.ok(homepageDocumentService.create(doc));
    }

    @Operation(summary = "修改首屏文档")
    @PutMapping("/api/homepage/documents/{id}")
    public Result<HomepageDocument> updateDocument(@Parameter(description = "文档ID") @PathVariable Long id,
                                                    @RequestBody HomepageDocument doc) {
        return Result.ok(homepageDocumentService.update(id, doc));
    }

    @Operation(summary = "删除首屏文档")
    @DeleteMapping("/api/homepage/documents/{id}")
    public Result<Void> deleteDocument(@Parameter(description = "文档ID") @PathVariable Long id) {
        homepageDocumentService.delete(id);
        return Result.ok();
    }

    // ==================== 站点配置 ====================

    @Operation(summary = "获取站点公开配置（白名单字段）")
    @GetMapping("/api/settings")
    public Result<List<SiteSetting>> listSettings() {
        return Result.ok(siteSettingService.listPublic());
    }

    @Operation(summary = "批量更新站点配置")
    @PutMapping("/api/settings")
    public Result<Void> updateSettings(@RequestBody Map<String, String> settings) {
        for (var entry : settings.entrySet()) {
            siteSettingService.update(entry.getKey(), entry.getValue());
        }
        return Result.ok();
    }
}
