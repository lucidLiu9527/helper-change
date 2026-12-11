package com.lhs.helperchange.service;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.entity.HomepageFile;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.mapper.HomepageFileMapper;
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
public class HomepageFileService {

    private final HomepageFileMapper homepageFileMapper;

    @Value("${helper.project.path:helper}")
    private String projectPath;

    private static final String[][] INITIAL_FILES = {
            {"index.md", "index.md", "MD", "首页入口文件"},
            {"HomeHero.vue", ".vitepress/theme/components/HomeHero.vue", "VUE", "首页Hero区域组件"},
            {"HomeFeatures.vue", ".vitepress/theme/components/HomeFeatures.vue", "VUE", "首页特性卡片组件"},
            {"HomeHeroImage.vue", ".vitepress/theme/components/HomeHeroImage.vue", "VUE", "首页Logo动画组件"},
            {"HomeFooter.vue", ".vitepress/theme/components/HomeFooter.vue", "VUE", "首页底部组件"},
            {"custom.css", ".vitepress/theme/custom.css", "CSS", "自定义主题样式"},
    };

    public List<HomepageFile> list() {
        return homepageFileMapper.selectListByQuery(
                QueryWrapper.create().orderBy("sort_order", true));
    }

    public HomepageFile getById(Long id) {
        HomepageFile file = homepageFileMapper.selectOneById(id);
        if (file == null) {
            throw new BusinessException(ResultCodeEnum.HOMEPAGE_FILE_NOT_FOUND);
        }
        return file;
    }

    @Transactional
    public HomepageFile create(HomepageFile file) {
        if (file.getFilePath() != null) {
            HomepageFile existing = homepageFileMapper.selectOneByQuery(
                    QueryWrapper.create().where("file_path = ?", file.getFilePath()));
            if (existing != null) {
                throw new BusinessException(ResultCodeEnum.HOMEPAGE_FILE_PATH_EXISTS);
            }
        }
        file.setId(null);
        homepageFileMapper.insert(file);
        writeToFilesystem(file);
        return file;
    }

    @Transactional
    public HomepageFile update(Long id, HomepageFile file) {
        HomepageFile existing = getById(id);
        if (file.getFileName() != null) {
            existing.setFileName(file.getFileName());
        }
        if (file.getFilePath() != null) {
            existing.setFilePath(file.getFilePath());
        }
        if (file.getContent() != null) {
            existing.setContent(file.getContent());
        }
        if (file.getFileType() != null) {
            existing.setFileType(file.getFileType());
        }
        if (file.getDescription() != null) {
            existing.setDescription(file.getDescription());
        }
        if (file.getSortOrder() != null) {
            existing.setSortOrder(file.getSortOrder());
        }
        homepageFileMapper.update(existing);
        writeToFilesystem(existing);
        return existing;
    }

    @Transactional
    public void delete(Long id) {
        HomepageFile file = getById(id);
        deleteFromFilesystem(file);
        homepageFileMapper.deleteById(id);
    }

    private Path resolveFilePath(String filePath) {
        Path docsDir = Paths.get(projectPath).toAbsolutePath().resolve("docs");
        // 强制校验文件路径位于 docs/ 内，防止 via filePath 越界读写
        return PathSafety.safeResolve(docsDir, filePath);
    }

    private void writeToFilesystem(HomepageFile file) {
        if (file.getFilePath() == null || file.getContent() == null) return;
        try {
            Path path = resolveFilePath(file.getFilePath());
            Files.createDirectories(path.getParent());
            Files.writeString(path, file.getContent());
        } catch (IOException e) {
            log.warn("写入首屏模板文件到磁盘失败: {}", file.getFilePath(), e);
        }
    }

    private void deleteFromFilesystem(HomepageFile file) {
        if (file.getFilePath() == null) return;
        try {
            Path path = resolveFilePath(file.getFilePath());
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("删除首屏模板文件失败: {}", file.getFilePath(), e);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void initFromDisk() {
        Path docsDir = Paths.get(projectPath).toAbsolutePath().resolve("docs");

        for (int i = 0; i < INITIAL_FILES.length; i++) {
            String[] def = INITIAL_FILES[i];
            HomepageFile existing = homepageFileMapper.selectOneByQuery(
                    QueryWrapper.create().where("file_path = ?", def[1]));
            if (existing != null) continue;

            Path filePath = docsDir.resolve(def[1]);
            if (!Files.exists(filePath)) continue;

            try {
                String content = Files.readString(filePath);
                HomepageFile file = HomepageFile.builder()
                        .fileName(def[0])
                        .filePath(def[1])
                        .content(content)
                        .fileType(def[2])
                        .description(def[3])
                        .sortOrder(i)
                        .build();
                homepageFileMapper.insert(file);
                log.info("[homepage] 初始化模板文件: {}", def[0]);
            } catch (IOException e) {
                log.warn("[homepage] 读取文件失败: {}", filePath, e);
            }
        }
    }
}
