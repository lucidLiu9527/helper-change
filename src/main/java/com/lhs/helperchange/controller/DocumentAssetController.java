package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.entity.Document;
import com.lhs.helperchange.entity.DocumentAsset;
import com.lhs.helperchange.service.DocumentAssetService;
import com.lhs.helperchange.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "文档资源", description = "文档关联的图片/视频资源管理")
@RestController
@RequiredArgsConstructor
public class DocumentAssetController {

    private final DocumentAssetService documentAssetService;
    private final DocumentService documentService;

    @Operation(summary = "获取文档下的所有资源")
    @GetMapping("/api/documents/{docId}/assets")
    public Result<List<DocumentAsset>> listByDocumentId(@Parameter(description = "文档ID") @PathVariable Long docId) {
        return Result.ok(documentAssetService.listByDocumentId(docId));
    }

    @Operation(summary = "根据ID获取资源")
    @GetMapping("/api/assets/{id}")
    public Result<DocumentAsset> getById(@Parameter(description = "资源ID") @PathVariable Long id) {
        return Result.ok(documentAssetService.getById(id));
    }

    @Operation(summary = "新增资源")
    @PostMapping("/api/documents/{docId}/assets")
    public Result<DocumentAsset> create(@Parameter(description = "文档ID") @PathVariable Long docId,
                                        @RequestBody DocumentAsset asset) {
        asset.setDocumentId(docId);
        return Result.ok(documentAssetService.create(asset));
    }

    @Operation(summary = "上传资源文件")
    @PostMapping("/api/documents/{docId}/assets/upload")
    public Result<DocumentAsset> upload(@Parameter(description = "文档ID") @PathVariable Long docId,
                                        @RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "fileName", required = false) String fileName) {
        return Result.ok(documentAssetService.upload(docId, fileName, file));
    }

    @Operation(summary = "修改资源")
    @PutMapping("/api/assets/{id}")
    public Result<DocumentAsset> update(@Parameter(description = "资源ID") @PathVariable Long id,
                                        @RequestBody DocumentAsset asset) {
        return Result.ok(documentAssetService.update(id, asset));
    }

    @Operation(summary = "删除资源")
    @DeleteMapping("/api/assets/{id}")
    public Result<Void> delete(@Parameter(description = "资源ID") @PathVariable Long id) {
        documentAssetService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "清理文档中未引用的资源")
    @PostMapping("/api/documents/{docId}/assets/cleanup")
    public Result<Void> cleanup(@Parameter(description = "文档ID") @PathVariable Long docId,
                                @RequestBody List<String> usedUrls) {
        documentAssetService.cleanupOrphanedAssets(docId, usedUrls);
        return Result.ok();
    }

    @Operation(summary = "获取分类下的图片文件名列表")
    @GetMapping("/api/categories/{code}/images")
    public Result<List<String>> listImages(@Parameter(description = "分类编码") @PathVariable String code) {
        return Result.ok(documentAssetService.listImageFileNames(code));
    }

    @Operation(summary = "根据分类编码获取文档列表")
    @GetMapping("/api/categories/{code}/documents")
    public Result<List<Document>> listByCategoryCode(@Parameter(description = "分类编码，如 user、asset") @PathVariable String code) {
        boolean publishedOnly = !isAuthenticated();
        return Result.ok(documentService.listByCategoryCode(code, publishedOnly));
    }

    private boolean isAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    @Operation(summary = "根据分类编码和slug获取单个文档")
    @GetMapping("/api/categories/{code}/documents/{slug}")
    public Result<Document> getByCategoryAndSlug(
            @Parameter(description = "分类编码") @PathVariable String code,
            @Parameter(description = "文档标识") @PathVariable String slug) {
        Document doc = documentService.getByCategoryAndSlug(code, slug);
        if (!isAuthenticated() && !"PUBLISHED".equals(doc.getStatus())) {
            throw new com.lhs.helperchange.exception.BusinessException(
                    com.lhs.helperchange.common.result.ResultCodeEnum.DOCUMENT_NOT_FOUND);
        }
        return Result.ok(doc);
    }
}
