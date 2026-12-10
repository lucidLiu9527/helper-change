package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.entity.Document;
import com.lhs.helperchange.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "文档管理", description = "文档的增删改查及搜索")
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @Operation(summary = "获取所有文档")
    @GetMapping
    public Result<List<Document>> listAll() {
        return Result.ok(documentService.listAll());
    }

    @Operation(summary = "搜索文档")
    @GetMapping("/search")
    public Result<List<Document>> search(@Parameter(description = "搜索关键词") @RequestParam String keyword) {
        return Result.ok(documentService.search(keyword));
    }

    @Operation(summary = "根据ID获取文档")
    @GetMapping("/{id}")
    public Result<Document> getById(@Parameter(description = "文档ID") @PathVariable Long id) {
        return Result.ok(documentService.getById(id));
    }

    @Operation(summary = "新增文档")
    @PostMapping
    public Result<Document> create(@RequestBody Document document) {
        return Result.ok(documentService.create(document));
    }

    @Operation(summary = "修改文档")
    @PutMapping("/{id}")
    public Result<Document> update(@Parameter(description = "文档ID") @PathVariable Long id,
                                   @RequestBody Document document) {
        return Result.ok(documentService.update(id, document));
    }

    @Operation(summary = "删除文档")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@Parameter(description = "文档ID") @PathVariable Long id) {
        documentService.delete(id);
        return Result.ok();
    }
}
