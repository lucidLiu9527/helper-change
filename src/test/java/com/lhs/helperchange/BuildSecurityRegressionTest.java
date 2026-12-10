package com.lhs.helperchange;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class BuildSecurityRegressionTest {

    @Test
    void buildErrorPathCompletesSseWithoutDelegatingToErrorDispatch() throws IOException {
        String source = Files.readString(Path.of("src/main/java/com/lhs/helperchange/service/BuildService.java"));
        Matcher matcher = Pattern.compile("catch \\(Exception e\\) \\{([\\s\\S]*?)\\n        \\} finally")
                .matcher(source);

        assertThat(matcher.find()).isTrue();
        String catchBlock = matcher.group(1);

        assertThat(catchBlock).contains("sendEvent(emitter, \"error\"");
        assertThat(catchBlock).contains("emitter.complete();");
        assertThat(catchBlock).doesNotContain("completeWithError");
    }

    @Test
    void securityAllowsServletErrorDispatchesAfterStreamingResponsesAreCommitted() throws IOException {
        String source = Files.readString(Path.of("src/main/java/com/lhs/helperchange/config/SecurityConfig.java"));

        assertThat(source).contains("DispatcherType.ERROR");
    }

    @Test
    void securityAllowsAsyncDispatchesAfterSseCompletion() throws IOException {
        String source = Files.readString(Path.of("src/main/java/com/lhs/helperchange/config/SecurityConfig.java"));

        assertThat(source).contains("DispatcherType.ASYNC");
    }
}
