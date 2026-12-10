package com.lhs.helperchange.controller;

import com.lhs.helperchange.common.result.Result;
import com.lhs.helperchange.dto.DocCommentCreateDto;
import com.lhs.helperchange.dto.DocCommentResolveDto;
import com.lhs.helperchange.dto.DocSnapshotCreateDto;
import com.lhs.helperchange.entity.DocComment;
import com.lhs.helperchange.entity.DocSnapshot;
import com.lhs.helperchange.service.CollaborationService;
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

@Tag(name = "文档协作", description = "文档批注、快照与协作状态")
@RestController
@RequestMapping("/api/documents/{docId}")
@RequiredArgsConstructor
public class CollaborationController {

    private final CollaborationService collaborationService;

    @Operation(summary = "查询文档批注")
    @GetMapping("/comments")
    public Result<List<DocComment>> listComments(@Parameter(description = "文档ID") @PathVariable Long docId) {
        return Result.ok(collaborationService.listComments(docId));
    }

    @Operation(summary = "新增文档批注")
    @PostMapping("/comments")
    public Result<DocComment> createComment(@Parameter(description = "文档ID") @PathVariable Long docId,
                                            @Valid @RequestBody DocCommentCreateDto dto) {
        return Result.ok(collaborationService.createComment(docId, dto));
    }

    @Operation(summary = "更新批注解决状态")
    @PutMapping("/comments/{commentId}/resolved")
    public Result<DocComment> setCommentResolved(@Parameter(description = "文档ID") @PathVariable Long docId,
                                                 @Parameter(description = "批注ID") @PathVariable Long commentId,
                                                 @Valid @RequestBody DocCommentResolveDto dto) {
        return Result.ok(collaborationService.setCommentResolved(docId, commentId, dto));
    }

    @Operation(summary = "删除文档批注")
    @DeleteMapping("/comments/{commentId}")
    public Result<Void> deleteComment(@Parameter(description = "文档ID") @PathVariable Long docId,
                                      @Parameter(description = "批注ID") @PathVariable Long commentId) {
        collaborationService.deleteComment(docId, commentId);
        return Result.ok();
    }

    @Operation(summary = "查询文档快照")
    @GetMapping("/snapshots")
    public Result<List<DocSnapshot>> listSnapshots(@Parameter(description = "文档ID") @PathVariable Long docId) {
        return Result.ok(collaborationService.listSnapshots(docId));
    }

    @Operation(summary = "新增文档快照")
    @PostMapping("/snapshots")
    public Result<DocSnapshot> createSnapshot(@Parameter(description = "文档ID") @PathVariable Long docId,
                                              @Valid @RequestBody DocSnapshotCreateDto dto) {
        return Result.ok(collaborationService.createSnapshot(docId, dto));
    }

    @Operation(summary = "删除文档快照")
    @DeleteMapping("/snapshots/{snapshotId}")
    public Result<Void> deleteSnapshot(@Parameter(description = "文档ID") @PathVariable Long docId,
                                       @Parameter(description = "快照ID") @PathVariable Long snapshotId) {
        collaborationService.deleteSnapshot(docId, snapshotId);
        return Result.ok();
    }
}
