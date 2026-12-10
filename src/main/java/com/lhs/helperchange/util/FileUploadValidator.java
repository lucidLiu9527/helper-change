package com.lhs.helperchange.util;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class FileUploadValidator {

    private final Set<String> allowedExtensions;

    public FileUploadValidator(@Value("${helper.upload.allowed-extensions}") String extensions) {
        this.allowedExtensions = Arrays.stream(extensions.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        String ext = extractExtension(originalName);
        if (!allowedExtensions.contains(ext)) {
            throw new BusinessException(ResultCodeEnum.FILE_TYPE_NOT_ALLOWED);
        }
    }

    public void validateFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR);
        }
        String ext = extractExtension(fileName);
        if (!allowedExtensions.contains(ext)) {
            throw new BusinessException(ResultCodeEnum.FILE_TYPE_NOT_ALLOWED);
        }
    }

    private String extractExtension(String fileName) {
        int dotIdx = fileName.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIdx + 1).toLowerCase();
    }
}
