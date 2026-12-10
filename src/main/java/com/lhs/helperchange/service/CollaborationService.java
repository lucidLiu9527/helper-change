package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.dto.DocCommentCreateDto;
import com.lhs.helperchange.dto.DocCommentResolveDto;
import com.lhs.helperchange.dto.DocSnapshotCreateDto;
import com.lhs.helperchange.entity.DocComment;
import com.lhs.helperchange.entity.DocSnapshot;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.DocCommentMapper;
import com.lhs.helperchange.mapper.DocSnapshotMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CollaborationService {

    private static final int MAX_SNAPSHOTS_PER_DOC = 12;

    private final DocumentService documentService;
    private final DocCommentMapper docCommentMapper;
    private final DocSnapshotMapper docSnapshotMapper;

    public List<DocComment> listComments(Long docId) {
        documentService.getById(docId);
        return docCommentMapper.selectListByQuery(
                QueryWrapper.create()
                        .where("doc_id = ?", docId)
                        .orderBy("resolved", true)
                        .orderBy("created_at", false)
                        .orderBy("id", false));
    }

    @Transactional
    public DocComment createComment(Long docId, DocCommentCreateDto dto) {
        documentService.getById(docId);
        LocalDateTime now = LocalDateTime.now();
        DocComment comment = DocComment.builder()
                .docId(docId)
                .text(dto.getText().trim())
                .userName(dto.getUserName().trim())
                .resolved(false)
                .createdAt(now)
                .updatedAt(now)
                .build();
        docCommentMapper.insert(comment);
        return comment;
    }

    @Transactional
    public DocComment setCommentResolved(Long docId, Long commentId, DocCommentResolveDto dto) {
        DocComment comment = getCommentInDoc(docId, commentId);
        if (Boolean.TRUE.equals(dto.getResolved())) {
            comment.setResolved(true);
            comment.setResolvedBy(dto.getUserName().trim());
            comment.setResolvedAt(LocalDateTime.now());
        } else {
            comment.setResolved(false);
            comment.setResolvedBy(null);
            comment.setResolvedAt(null);
        }
        comment.setUpdatedAt(LocalDateTime.now());
        docCommentMapper.update(comment);
        return comment;
    }

    @Transactional
    public void deleteComment(Long docId, Long commentId) {
        getCommentInDoc(docId, commentId);
        docCommentMapper.deleteById(commentId);
    }

    public List<DocSnapshot> listSnapshots(Long docId) {
        documentService.getById(docId);
        return docSnapshotMapper.selectListByQuery(
                QueryWrapper.create()
                        .where("doc_id = ?", docId)
                        .orderBy("created_at", false)
                        .orderBy("id", false));
    }

    @Transactional
    public DocSnapshot createSnapshot(Long docId, DocSnapshotCreateDto dto) {
        documentService.getById(docId);
        String content = dto.getContent();
        LocalDateTime now = LocalDateTime.now();
        DocSnapshot snapshot = DocSnapshot.builder()
                .docId(docId)
                .docTitle(blankToNull(dto.getDocTitle()))
                .label(resolveSnapshotLabel(dto.getLabel()))
                .content(content)
                .contentHash(sha256(content))
                .contentLength(content.length())
                .userName(resolveUserName(dto.getUserName()))
                .createdAt(now)
                .updatedAt(now)
                .build();
        docSnapshotMapper.insert(snapshot);
        pruneOldSnapshots(docId);
        return snapshot;
    }

    @Transactional
    public void deleteSnapshot(Long docId, Long snapshotId) {
        getSnapshotInDoc(docId, snapshotId);
        docSnapshotMapper.deleteById(snapshotId);
    }

    private DocComment getCommentInDoc(Long docId, Long commentId) {
        documentService.getById(docId);
        DocComment comment = docCommentMapper.selectOneByQuery(
                QueryWrapper.create()
                        .where("id = ?", commentId)
                        .where("doc_id = ?", docId));
        if (comment == null) {
            throw new BusinessException(ResultCodeEnum.COMMENT_NOT_FOUND);
        }
        return comment;
    }

    private DocSnapshot getSnapshotInDoc(Long docId, Long snapshotId) {
        documentService.getById(docId);
        DocSnapshot snapshot = docSnapshotMapper.selectOneByQuery(
                QueryWrapper.create()
                        .where("id = ?", snapshotId)
                        .where("doc_id = ?", docId));
        if (snapshot == null) {
            throw new BusinessException(ResultCodeEnum.SNAPSHOT_NOT_FOUND);
        }
        return snapshot;
    }

    private void pruneOldSnapshots(Long docId) {
        List<DocSnapshot> snapshots = listSnapshots(docId);
        if (snapshots.size() <= MAX_SNAPSHOTS_PER_DOC) {
            return;
        }
        snapshots.stream()
                .skip(MAX_SNAPSHOTS_PER_DOC)
                .map(DocSnapshot::getId)
                .forEach(docSnapshotMapper::deleteById);
    }

    private String resolveSnapshotLabel(String label) {
        String trimmed = label == null ? "" : label.trim();
        if (!trimmed.isEmpty()) {
            return trimmed;
        }
        return "快照 " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private String resolveUserName(String userName) {
        String trimmed = userName == null ? "" : userName.trim();
        return trimmed.isEmpty() ? "管理员" : trimmed;
    }

    private String blankToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    private String sha256(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
