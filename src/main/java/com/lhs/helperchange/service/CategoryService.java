package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.dto.CategoryDocTreeDto;
import com.lhs.helperchange.dto.DocumentSummaryDto;
import com.lhs.helperchange.dto.SyncCategoryDto;
import com.lhs.helperchange.dto.SyncDocumentDto;
import com.lhs.helperchange.entity.Category;
import com.lhs.helperchange.entity.Document;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.CategoryMapper;
import com.lhs.helperchange.mapper.DocumentMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final DocumentMapper documentMapper;

    public List<Category> listAll() {
        return categoryMapper.selectListByQuery(
                QueryWrapper.create().orderBy("sort_order", true));
    }

    public List<Category> listTree() {
        List<Category> all = categoryMapper.selectListByQuery(
                QueryWrapper.create().orderBy("sort_order", true));
        Map<Long, List<Category>> parentMap = all.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(Category::getParentId));

        List<Category> roots = all.stream()
                .filter(c -> c.getParentId() == null)
                .toList();

        for (Category root : roots) {
            buildChildren(root, parentMap);
        }
        return roots;
    }

    public List<CategoryDocTreeDto> listTreeWithDocs(boolean publishedOnly) {
        List<Category> categories = listAll();
        return categories.stream()
                .map(category -> {
                    QueryWrapper docQuery = QueryWrapper.create()
                            .where("category_id = ?", category.getId())
                            .orderBy("sort_order", true);
                    if (publishedOnly) {
                        docQuery.where("status = ?", "PUBLISHED");
                    }
                    List<Document> docs = documentMapper.selectListByQuery(docQuery);
                    List<DocumentSummaryDto> summaries = docs.stream()
                            .map(doc -> DocumentSummaryDto.builder()
                                    .id(doc.getId())
                                    .title(doc.getTitle())
                                    .slug(doc.getSlug())
                                    .sortOrder(doc.getSortOrder())
                                    .status(doc.getStatus())
                                    .build())
                            .toList();
                    return CategoryDocTreeDto.builder()
                            .id(category.getId())
                            .name(category.getName())
                            .code(category.getCode())
                            .sortOrder(category.getSortOrder())
                            .documents(summaries)
                            .build();
                })
                .filter(item -> !publishedOnly || !item.getDocuments().isEmpty())
                .toList();
    }

    public List<SyncCategoryDto> listForSync() {
        List<Category> categories = listAll();
        return categories.stream()
                .map(category -> {
                    List<Document> docs = documentMapper.selectListByQuery(
                            QueryWrapper.create()
                                    .where("category_id = ?", category.getId())
                                    .where("status = ?", "PUBLISHED")
                                    .orderBy("sort_order", true));
                    if (docs.isEmpty()) {
                        return null;
                    }
                    List<SyncDocumentDto> syncDocs = docs.stream()
                            .map(doc -> SyncDocumentDto.builder()
                                    .title(doc.getTitle())
                                    .slug(doc.getSlug())
                                    .content(doc.getContent())
                                    .frontmatter(doc.getFrontmatter())
                                    .sortOrder(doc.getSortOrder())
                                    .build())
                            .toList();
                    return SyncCategoryDto.builder()
                            .code(category.getCode())
                            .name(category.getName())
                            .sortOrder(category.getSortOrder())
                            .documents(syncDocs)
                            .build();
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private void buildChildren(Category parent, Map<Long, List<Category>> parentMap) {
        List<Category> children = parentMap.get(parent.getId());
        if (children != null) {
            parent.setChildren(children);
            for (Category child : children) {
                buildChildren(child, parentMap);
            }
        }
    }

    public Category getById(Long id) {
        Category category = categoryMapper.selectOneById(id);
        if (category == null) {
            throw new BusinessException(ResultCodeEnum.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    public Category getByCode(String code) {
        Category category = categoryMapper.selectOneByQuery(
                QueryWrapper.create().where("code = ?", code));
        if (category == null) {
            throw new BusinessException(ResultCodeEnum.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    private boolean existsByCode(String code) {
        return categoryMapper.selectCountByQuery(
                QueryWrapper.create().where("code = ?", code)) > 0;
    }

    @Transactional
    public Category create(Category category) {
        if (existsByCode(category.getCode())) {
            throw new BusinessException(ResultCodeEnum.CATEGORY_CODE_EXISTS);
        }
        category.setId(null);
        categoryMapper.insert(category);
        return category;
    }

    @Transactional
    public Category update(Long id, Category category) {
        Category existing = getById(id);
        if (category.getCode() != null && !category.getCode().equals(existing.getCode())
                && existsByCode(category.getCode())) {
            throw new BusinessException(ResultCodeEnum.CATEGORY_CODE_EXISTS);
        }
        if (category.getName() != null) {
            existing.setName(category.getName());
        }
        if (category.getCode() != null) {
            existing.setCode(category.getCode());
        }
        if (category.getParentId() != null) {
            existing.setParentId(category.getParentId());
        }
        if (category.getSortOrder() != null) {
            existing.setSortOrder(category.getSortOrder());
        }
        if (category.getDescription() != null) {
            existing.setDescription(category.getDescription());
        }
        categoryMapper.update(existing);
        return existing;
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        documentMapper.deleteByQuery(
                QueryWrapper.create().where("category_id = ?", id));
        categoryMapper.deleteById(id);
    }
}
