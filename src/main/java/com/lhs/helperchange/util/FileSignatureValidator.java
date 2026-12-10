package com.lhs.helperchange.util;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/** 按文件头（magic bytes）识别真实类型，防止改后缀绕过扩展名校验。 */
@Component
public class FileSignatureValidator {

    public String detect(MultipartFile file) throws IOException {
        byte[] head = new byte[16];
        try (InputStream in = file.getInputStream()) {
            int read = in.readNBytes(head, 0, head.length);
            if (read <= 0) {
                return null;
            }
        }
        if (startsWith(head, 0x89, 0x50, 0x4E, 0x47)) return "png";
        if (startsWith(head, 0xFF, 0xD8, 0xFF)) return "jpg";
        if (startsWith(head, 0x47, 0x49, 0x46, 0x38)) return "gif";
        if (startsWith(head, 0x1A, 0x45, 0xDF, 0xA3)) return "webm";
        if (startsWith(head, 0x52, 0x49, 0x46, 0x46) && at(head, 8, 'W', 'E', 'B', 'P')) return "webp";
        if (startsWith(head, 0x25, 0x50, 0x44, 0x46)) return "pdf";
        if (at(head, 4, 'f', 't', 'y', 'p')) return "mp4";
        return null;
    }

    private boolean startsWith(byte[] b, int... sig) {
        if (b.length < sig.length) return false;
        for (int i = 0; i < sig.length; i++) {
            if ((b[i] & 0xFF) != sig[i]) return false;
        }
        return true;
    }

    private boolean at(byte[] b, int offset, char... chars) {
        if (b.length < offset + chars.length) return false;
        for (int i = 0; i < chars.length; i++) {
            if (b[offset + i] != (byte) chars[i]) return false;
        }
        return true;
    }
}
