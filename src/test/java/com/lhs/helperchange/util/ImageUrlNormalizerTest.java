package com.lhs.helperchange.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ImageUrlNormalizerTest {

    @Test
    void normalizeAbsoluteHttpUrl() {
        String input = "![](http://192.0.2.1/helper/image/asset/test.png)";
        String expected = "![](/image/asset/test.png)";
        assertEquals(expected, ImageUrlNormalizer.normalizeContent(input));
    }

    @Test
    void normalizeAbsoluteHttpsUrl() {
        String input = "![](https://192.0.2.1/image/user/avatar.png)";
        String expected = "![](/image/user/avatar.png)";
        assertEquals(expected, ImageUrlNormalizer.normalizeContent(input));
    }

    @Test
    void nullContentReturnsNull() {
        assertNull(ImageUrlNormalizer.normalizeContent(null));
    }
}
