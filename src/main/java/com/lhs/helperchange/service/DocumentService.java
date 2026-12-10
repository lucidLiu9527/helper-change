package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.entity.Category;
import com.lhs.helperchange.entity.Document;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.DocumentMapper;
import com.lhs.helperchange.util.ImageUrlNormalizer;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentMapper documentMapper;
    private final CategoryService categoryService;

    public List<Document> listAll() {
        return documentMapper.selectAll();
    }

    public List<Document> listByCategoryCode(String code) {
        return listByCategoryCode(code, true);
    }

    public List<Document> listByCategoryCode(String code, boolean publishedOnly) {
        Category category = categoryService.getByCode(code);
        QueryWrapper query = QueryWrapper.create()
                .where("category_id = ?", category.getId())
                .orderBy("sort_order", true);
        if (publishedOnly) {
            query.where("status = ?", "PUBLISHED");
        }
        return documentMapper.selectListByQuery(query);
    }

    public List<Document> listByCategoryId(Long categoryId) {
        return documentMapper.selectListByQuery(
                QueryWrapper.create()
                        .where("category_id = ?", categoryId)
                        .orderBy("sort_order", true));
    }

    public List<Document> search(String keyword) {
        return documentMapper.searchByKeyword(keyword);
    }

    public Document getByCategoryAndSlug(String code, String slug) {
        Category category = categoryService.getByCode(code);
        Document document = documentMapper.selectOneByQuery(
                QueryWrapper.create()
                        .where("category_id = ?", category.getId())
                        .where("slug = ?", slug));
        if (document == null) {
            throw new BusinessException(ResultCodeEnum.DOCUMENT_NOT_FOUND);
        }
        return document;
    }

    public Document getById(Long id) {
        Document document = documentMapper.selectOneById(id);
        if (document == null) {
            throw new BusinessException(ResultCodeEnum.DOCUMENT_NOT_FOUND);
        }
        return document;
    }

    @Transactional
    public Document create(Document document) {
        if (document.getCategoryId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        categoryService.getById(document.getCategoryId());

        if (existsByCategoryIdAndSlug(document.getCategoryId(), document.getSlug())) {
            throw new BusinessException(ResultCodeEnum.DOCUMENT_SLUG_EXISTS);
        }
        document.setId(null);
        if (document.getStatus() == null) {
            document.setStatus("PUBLISHED");
        }
        if (document.getContent() != null) {
            document.setContent(ImageUrlNormalizer.normalizeContent(document.getContent()));
        }
        documentMapper.insert(document);
        return document;
    }

    @Transactional
    public Document update(Long id, Document document) {
        Document existing = getById(id);

        if (document.getSlug() != null
                && !document.getSlug().equals(existing.getSlug())
                && existsByCategoryIdAndSlug(existing.getCategoryId(), document.getSlug())) {
            throw new BusinessException(ResultCodeEnum.DOCUMENT_SLUG_EXISTS);
        }

        if (document.getTitle() != null) {
            existing.setTitle(document.getTitle());
        }
        if (document.getSlug() != null) {
            existing.setSlug(document.getSlug());
        }
        if (document.getContent() != null) {
            existing.setContent(ImageUrlNormalizer.normalizeContent(document.getContent()));
        }
        if (document.getFrontmatter() != null) {
            existing.setFrontmatter(document.getFrontmatter());
        }
        if (document.getStatus() != null) {
            existing.setStatus(document.getStatus());
        }
        if (document.getSortOrder() != null) {
            existing.setSortOrder(document.getSortOrder());
        }
        documentMapper.update(existing);
        return existing;
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        documentMapper.deleteById(id);
    }

    private boolean existsByCategoryIdAndSlug(Long categoryId, String slug) {
        return documentMapper.selectCountByQuery(
                QueryWrapper.create()
                        .where("category_id = ?", categoryId)
                        .where("slug = ?", slug)) > 0;
    }
}
