package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.entity.Category;
import com.lhs.helperchange.entity.Document;
import com.lhs.helperchange.entity.DocumentAsset;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.DocumentAssetMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.lhs.helperchange.util.FileUploadValidator;
import com.lhs.helperchange.util.PathSafety;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentAssetService {

    private final DocumentAssetMapper documentAssetMapper;
    private final DocumentService documentService;
    private final CategoryService categoryService;
    private final FileUploadValidator fileUploadValidator;

    @Value("${helper.docs.path:helper/docs/guide}")
    private String docsBasePath;

    public List<DocumentAsset> listByDocumentId(Long documentId) {
        documentService.getById(documentId);
        return documentAssetMapper.selectListByQuery(
                QueryWrapper.create()
                        .where("document_id = ?", documentId)
                        .orderBy("sort_order", true));
    }

    public DocumentAsset getById(Long id) {
        DocumentAsset asset = documentAssetMapper.selectOneById(id);
        if (asset == null) {
            throw new BusinessException(ResultCodeEnum.ASSET_NOT_FOUND);
        }
        return asset;
    }

    @Transactional
    public DocumentAsset create(DocumentAsset asset) {
        if (asset.getDocumentId() == null) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        documentService.getById(asset.getDocumentId());
        asset.setId(null);
        documentAssetMapper.insert(asset);
        return asset;
    }

    @Transactional
    public DocumentAsset update(Long id, DocumentAsset asset) {
        DocumentAsset existing = getById(id);
        if (asset.getFileName() != null) {
            existing.setFileName(asset.getFileName());
        }
        if (asset.getUrl() != null) {
            existing.setUrl(asset.getUrl());
        }
        if (asset.getAssetType() != null) {
            existing.setAssetType(asset.getAssetType());
        }
        if (asset.getAltText() != null) {
            existing.setAltText(asset.getAltText());
        }
        if (asset.getFileSize() != null) {
            existing.setFileSize(asset.getFileSize());
        }
        if (asset.getSortOrder() != null) {
            existing.setSortOrder(asset.getSortOrder());
        }
        documentAssetMapper.update(existing);
        return existing;
    }

    @Transactional
    public DocumentAsset upload(Long documentId, String fileName, MultipartFile file) {
        fileUploadValidator.validate(file);
        Document doc = documentService.getById(documentId);
        Category category = categoryService.getById(doc.getCategoryId());
        String categoryCode = category.getCode();

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        String ext = "";
        int dotIdx = originalName.lastIndexOf('.');
        if (dotIdx > 0) ext = originalName.substring(dotIdx).toLowerCase();

        String baseName;
        if (fileName == null || fileName.isBlank()) {
            baseName = String.valueOf(System.currentTimeMillis());
        } else {
            try {
                baseName = Paths.get(fileName).getFileName().toString();
            } catch (InvalidPathException e) {
                baseName = String.valueOf(System.currentTimeMillis());
            }
            baseName = baseName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
            if (baseName.isBlank() || ".".equals(baseName) || "..".equals(baseName)) {
                baseName = String.valueOf(System.currentTimeMillis());
            }
            if (!ext.isEmpty() && baseName.toLowerCase().endsWith(ext.toLowerCase())) {
                baseName = baseName.substring(0, baseName.length() - ext.length());
            }
            if (baseName.length() > 100) {
                baseName = baseName.substring(0, 100);
            }
        }
        String targetName = baseName + ext;

        Path dirPath = Paths.get(docsBasePath).toAbsolutePath().getParent()
                .resolve("public/image/" + categoryCode);
        try {
            Files.createDirectories(dirPath);
            Path filePath = PathSafety.safeResolve(dirPath, targetName);
            file.transferTo(filePath);

            String url = "/image/" + categoryCode + "/" + targetName;
            String mimeType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
            String assetType = mimeType.startsWith("image/") ? "IMAGE" : "FILE";

            DocumentAsset asset = DocumentAsset.builder()
                    .documentId(documentId)
                    .assetType(assetType)
                    .fileName(fileName)
                    .url(url)
                    .fileSize(file.getSize())
                    .build();
            documentAssetMapper.insert(asset);
            return asset;
        } catch (IOException e) {
            log.error("文件上传失败: documentId={}, fileName={}", documentId, fileName, e);
            throw new BusinessException(ResultCodeEnum.UPLOAD_FAILED);
        }
    }

    @Transactional
    public void delete(Long id) {
        getById(id);
        documentAssetMapper.deleteById(id);
    }

    @Transactional
    public void cleanupOrphanedAssets(Long documentId, List<String> usedUrls) {
        documentService.getById(documentId);
        List<DocumentAsset> allAssets = documentAssetMapper.selectListByQuery(
                QueryWrapper.create().where("document_id = ?", documentId));

        for (DocumentAsset asset : allAssets) {
            if (!usedUrls.contains(asset.getUrl())) {
                deleteAssetFile(asset);
                documentAssetMapper.deleteById(asset.getId());
                log.info("清理孤立资源: id={}, url={}", asset.getId(), asset.getUrl());
            }
        }
    }

    private void deleteAssetFile(DocumentAsset asset) {
        if (asset.getUrl() == null) return;
        try {
            Path publicRoot = Paths.get(docsBasePath).toAbsolutePath().getParent().resolve("public");
            String relativePath = asset.getUrl();
            if (relativePath.startsWith("/")) relativePath = relativePath.substring(1);
            Path filePath = PathSafety.safeResolve(publicRoot, relativePath);
            Files.deleteIfExists(filePath);
        } catch (IOException | BusinessException e) {
            log.warn("删除资源文件失败: url={}", asset.getUrl(), e);
        }
    }

    public List<String> listImageFileNames(String categoryCode) {
        categoryService.getByCode(categoryCode);
        Path imageDir = Paths.get(docsBasePath).toAbsolutePath().getParent()
                .resolve("public/image/" + categoryCode);
        if (!Files.isDirectory(imageDir)) return List.of();
        try (Stream<Path> stream = Files.list(imageDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.warn("读取图片目录失败: {}", imageDir, e);
            return List.of();
        }
    }
}
