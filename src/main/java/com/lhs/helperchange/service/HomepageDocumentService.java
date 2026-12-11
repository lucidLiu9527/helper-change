package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.entity.HomepageDocument;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.HomepageDocumentMapper;
import com.lhs.helperchange.util.PathSafety;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HomepageDocumentService {

    private final HomepageDocumentMapper homepageDocumentMapper;

    @Value("${helper.project.path:helper}")
    private String projectPath;

    private static final String[][] INITIAL_DOCS = {
            {"服务条款", "terms-of-service", "footer/legal/terms-of-service.md"},
            {"隐私政策", "privacy-policy", "footer/legal/privacy-policy.md"},
    };

    public List<HomepageDocument> list() {
        return homepageDocumentMapper.selectListByQuery(
                QueryWrapper.create().orderBy("sort_order", true));
    }

    public List<HomepageDocument> listPublished() {
        return homepageDocumentMapper.selectListByQuery(
                QueryWrapper.create()
                        .where("status = ?", "PUBLISHED")
                        .orderBy("sort_order", true));
    }

    public HomepageDocument getBySlug(String slug) {
        HomepageDocument doc = homepageDocumentMapper.selectOneByQuery(
                QueryWrapper.create().where("slug = ?", slug));
        if (doc == null) {
            throw new BusinessException(ResultCodeEnum.HOMEPAGE_DOC_NOT_FOUND);
        }
        return doc;
    }

    /** 公开接口专用：只允许读取已发布的文档，草稿一律视为不存在 */
    public HomepageDocument getPublishedBySlug(String slug) {
        HomepageDocument doc = homepageDocumentMapper.selectOneByQuery(
                QueryWrapper.create()
                        .where("slug = ?", slug)
                        .and("status = ?", "PUBLISHED"));
        if (doc == null) {
            throw new BusinessException(ResultCodeEnum.HOMEPAGE_DOC_NOT_FOUND);
        }
        return doc;
    }

    public HomepageDocument getById(Long id) {
        HomepageDocument doc = homepageDocumentMapper.selectOneById(id);
        if (doc == null) {
            throw new BusinessException(ResultCodeEnum.HOMEPAGE_DOC_NOT_FOUND);
        }
        return doc;
    }

    @Transactional
    public HomepageDocument create(HomepageDocument doc) {
        if (doc.getSlug() != null) {
            HomepageDocument existing = homepageDocumentMapper.selectOneByQuery(
                    QueryWrapper.create().where("slug = ?", doc.getSlug()));
            if (existing != null) {
                throw new BusinessException(ResultCodeEnum.HOMEPAGE_DOC_SLUG_EXISTS);
            }
        }
        doc.setId(null);
        homepageDocumentMapper.insert(doc);
        writeToDisk(doc);
        return doc;
    }

    @Transactional
    public HomepageDocument update(Long id, HomepageDocument doc) {
        HomepageDocument existing = getById(id);
        if (doc.getTitle() != null) {
            existing.setTitle(doc.getTitle());
        }
        if (doc.getSlug() != null) {
            existing.setSlug(doc.getSlug());
        }
        if (doc.getFilePath() != null) {
            existing.setFilePath(doc.getFilePath());
        }
        if (doc.getContent() != null) {
            existing.setContent(doc.getContent());
        }
        if (doc.getStatus() != null) {
            existing.setStatus(doc.getStatus());
        }
        if (doc.getSortOrder() != null) {
            existing.setSortOrder(doc.getSortOrder());
        }
        homepageDocumentMapper.update(existing);
        writeToDisk(existing);
        return existing;
    }

    @Transactional
    public void delete(Long id) {
        HomepageDocument doc = getById(id);
        deleteFromDisk(doc);
        homepageDocumentMapper.deleteById(id);
    }

    private Path resolveDocsDir() {
        return Paths.get(projectPath).toAbsolutePath().resolve("docs");
    }

    /** 解析相对 docs/ 的路径并强制校验边界，防止读写越界文件 */
    private Path safeResolveDocPath(String filePath) {
        return PathSafety.safeResolve(resolveDocsDir(), filePath);
    }

    private void writeToDisk(HomepageDocument doc) {
        if (doc.getFilePath() == null || doc.getContent() == null) return;
        try {
            Path path = safeResolveDocPath(doc.getFilePath());
            Files.createDirectories(path.getParent());
            Files.writeString(path, doc.getContent());
        } catch (IOException e) {
            log.warn("写入首屏文档到磁盘失败: {}", doc.getFilePath(), e);
        }
    }

    private void deleteFromDisk(HomepageDocument doc) {
        if (doc.getFilePath() == null) return;
        try {
            Path path = safeResolveDocPath(doc.getFilePath());
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("删除首屏文档失败: {}", doc.getFilePath(), e);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void initFromDisk() {
        long count = homepageDocumentMapper.selectCountByQuery(QueryWrapper.create());
        if (count > 0) return;

        log.info("[homepage] 首屏文档表为空，从磁盘初始化...");
        Path docsDir = resolveDocsDir();

        for (int i = 0; i < INITIAL_DOCS.length; i++) {
            String[] def = INITIAL_DOCS[i];
            Path filePath = docsDir.resolve(def[2]);
            if (!Files.exists(filePath)) continue;

            try {
                String rawContent = Files.readString(filePath);

                HomepageDocument doc = HomepageDocument.builder()
                        .title(def[0])
                        .slug(def[1])
                        .filePath(def[2])
                        .content(rawContent)
                        .sortOrder(i)
                        .build();
                homepageDocumentMapper.insert(doc);
                log.info("[homepage] 初始化首屏文档: {}", def[0]);
            } catch (IOException e) {
                log.warn("[homepage] 读取文件失败: {}", filePath, e);
            }
        }
    }
}
