package com.lhs.helperchange.util;

import java.util.regex.Pattern;

public final class ImageUrlNormalizer {

    private static final Pattern ABSOLUTE_IMAGE = Pattern.compile(
            "https?://[^)\\s\"']+?/(?:helper/)?image/([^)\\s\"']+)"
    );

    private ImageUrlNormalizer() {
    }

    public static String normalizeContent(String content) {
        if (content == null || content.isBlank()) {
            return content;
        }
        return ABSOLUTE_IMAGE.matcher(content).replaceAll("/image/$1");
    }
}
