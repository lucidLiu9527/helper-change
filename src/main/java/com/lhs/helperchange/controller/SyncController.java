package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.SyncCategoryDto;
import com.lhs.helperchange.entity.HomepageDocument;
import com.lhs.helperchange.service.CategoryService;
import com.lhs.helperchange.service.HomepageDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "同步", description = "文档站点构建同步接口")
@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
public class SyncController {

    private final CategoryService categoryService;
    private final HomepageDocumentService homepageDocumentService;

    @Operation(summary = "导出已发布文档（供 sync-docs 使用）")
    @GetMapping("/guide")
    public Result<List<SyncCategoryDto>> exportGuide() {
        return Result.ok(categoryService.listForSync());
    }

    @Operation(summary = "导出已发布首屏文档")
    @GetMapping("/homepage")
    public Result<List<HomepageDocument>> exportHomepage() {
        return Result.ok(homepageDocumentService.listPublished());
    }
}
