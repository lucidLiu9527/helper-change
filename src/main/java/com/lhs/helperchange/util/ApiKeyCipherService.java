package com.lhs.helperchange.util;

import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.common.result.ResultCodeEnum;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * API 密钥对称加密：仅服务端可解密用于上游请求，前端不可读取明文。
 */
@Component
public class ApiKeyCipherService {

    private static final String PREFIX = "v1:";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    private final SecretKeySpec secretKey;

    public ApiKeyCipherService(@Value("${helper.ai.encryption-key}") String keyMaterial) {
        if (keyMaterial == null || keyMaterial.isBlank()) {
            throw new IllegalStateException("缺少 helper.ai.encryption-key 配置");
        }
        try {
            byte[] keyBytes = MessageDigest.getInstance("SHA-256")
                    .digest(keyMaterial.getBytes(StandardCharsets.UTF_8));
            this.secretKey = new SecretKeySpec(keyBytes, "AES");
        } catch (Exception e) {
            throw new IllegalStateException("初始化 AI 加密密钥失败", e);
        }
    }

    public String encrypt(String plainText) {
        if (plainText == null || plainText.isBlank()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR.getCode(), "API 密钥不能为空");
        }
        try {
            byte[] iv = new byte[IV_BYTES];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plainText.trim().getBytes(StandardCharsets.UTF_8));
            return PREFIX
                    + Base64.getEncoder().encodeToString(iv) + ":"
                    + Base64.getEncoder().encodeToString(cipherBytes);
        } catch (Exception e) {
            throw new BusinessException(ResultCodeEnum.FAIL.getCode(), "API 密钥加密失败");
        }
    }

    public String decrypt(String stored) {
        if (stored == null || !stored.startsWith(PREFIX)) {
            throw new BusinessException(ResultCodeEnum.FAIL.getCode(), "无效的密钥密文");
        }
        try {
            String payload = stored.substring(PREFIX.length());
            int sep = payload.indexOf(':');
            if (sep <= 0) {
                throw new IllegalArgumentException("bad cipher");
            }
            byte[] iv = Base64.getDecoder().decode(payload.substring(0, sep));
            byte[] cipherBytes = Base64.getDecoder().decode(payload.substring(sep + 1));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCodeEnum.FAIL.getCode(), "API 密钥解密失败");
        }
    }

    public String mask(String plainText) {
        if (plainText == null || plainText.isBlank()) {
            return "****";
        }
        String trimmed = plainText.trim();
        if (trimmed.length() <= 4) {
            return "****";
        }
        return "****" + trimmed.substring(trimmed.length() - 4);
    }
}
