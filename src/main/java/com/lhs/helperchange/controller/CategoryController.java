package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.CategoryDocTreeDto;
import com.lhs.helperchange.entity.Category;
import com.lhs.helperchange.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "文档分类", description = "文档分类的增删改查")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "获取所有分类")
    @GetMapping
    public Result<List<Category>> listAll() {
        return Result.ok(categoryService.listAll());
    }

    @Operation(summary = "获取分类树")
    @GetMapping("/tree")
    public Result<List<Category>> tree() {
        return Result.ok(categoryService.listTree());
    }

    @Operation(summary = "获取分类及文档树（供构建/sync使用）")
    @GetMapping("/tree-with-docs")
    public Result<List<CategoryDocTreeDto>> treeWithDocs() {
        return Result.ok(categoryService.listTreeWithDocs(true));
    }

    @Operation(summary = "获取分类及文档树（含草稿，需鉴权）")
    @GetMapping("/tree-with-docs/all")
    public Result<List<CategoryDocTreeDto>> treeWithDocsAll() {
        return Result.ok(categoryService.listTreeWithDocs(false));
    }

    @Operation(summary = "根据ID获取分类")
    @GetMapping("/{id}")
    public Result<Category> getById(@Parameter(description = "分类ID") @PathVariable Long id) {
        return Result.ok(categoryService.getById(id));
    }

    @Operation(summary = "新增分类")
    @PostMapping
    public Result<Category> create(@Valid @RequestBody Category category) {
        return Result.ok(categoryService.create(category));
    }

    @Operation(summary = "修改分类")
    @PutMapping("/{id}")
    public Result<Category> update(@Parameter(description = "分类ID") @PathVariable Long id,
                                   @RequestBody Category category) {
        return Result.ok(categoryService.update(id, category));
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@Parameter(description = "分类ID") @PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
