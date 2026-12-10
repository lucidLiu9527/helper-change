package com.lhs.helperchange.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class SitePreviewControllerTest {

    @TempDir
    Path dist;

    @Test
    void resolvesIndexAndHtmlPrettyPaths() throws Exception {
        Files.writeString(dist.resolve("index.html"), "<html></html>");
        Path guide = dist.resolve("guide/asset");
        Files.createDirectories(guide);
        Files.writeString(guide.resolve("asset.html"), "<html>asset</html>");

        assertThat(SitePreviewController.resolvePreviewFile(dist, ""))
                .isEqualTo(dist.resolve("index.html"));
        assertThat(SitePreviewController.resolvePreviewFile(dist, "guide/asset/asset"))
                .isEqualTo(guide.resolve("asset.html"));
    }

    @Test
    void rejectsPathEscape() throws Exception {
        Files.writeString(dist.resolve("index.html"), "<html></html>");
        assertThat(SitePreviewController.resolvePreviewFile(dist, "../secret")).isNull();
    }
}
