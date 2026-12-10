package com.lhs.helperchange.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class AiChatRequestDto {

    @NotNull
    private Long modelId;

    @Valid
    @NotNull
    private List<AiChatMessageDto> messages;

    private AiDocContextDto docContext;

  /** document | homepage-file | homepage-doc */
    private String contextKind;

    private AiHomepageContextDto homepageContext;

    @Data
    public static class AiHomepageContextDto {
        private String title;
        private String fileName;
        private String filePath;
        private String fileType;
        private String content;
        private String frontmatter;
        private String targetLabel;
        private List<AiFileContextDto> relatedFiles;
    }

    @Data
    public static class AiFileContextDto {
        private String id;
        private String label;
        private String title;
        private String fileName;
        private String filePath;
        private String fileType;
        private String content;
        private Boolean current;
    }

    @Data
    public static class AiChatMessageDto {
        @NotBlank
        @Pattern(regexp = "user|assistant")
        private String role;

        @NotBlank
        private String content;
    }

    @Data
    public static class AiDocContextDto {
        private String title;
        private String slug;
        private String categoryName;
        private String categoryCode;
        private String status;
        private String content;
        private String frontmatter;
    }
}
