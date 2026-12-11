package com.lhs.helperchange.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.config.AiProxyProperties;
import com.lhs.helperchange.dto.AiChatRequestDto;
import com.lhs.helperchange.entity.AiModel;
import com.lhs.helperchange.exception.BusinessException;
import com.lhs.helperchange.service.AiModelService;
import com.lhs.helperchange.service.AiPromptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Tag(name = "AI 对话", description = "服务端组装提示词并代理大模型流式请求")
@RestController
@RequiredArgsConstructor
public class AiProxyController {

    private final AiProxyProperties aiProxyProperties;
    private final AiModelService aiModelService;
    private final AiPromptService aiPromptService;
    private final ObjectMapper objectMapper;

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    @Operation(summary = "流式对话（密钥仅存服务端）")
    @PostMapping(value = "/api/ai/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public void chat(
            @Valid @RequestBody AiChatRequestDto request,
            HttpServletResponse response
    ) throws Exception {
        AiModel model = aiModelService.getById(request.getModelId());
        String apiKey = aiModelService.decryptApiKey(model);
        String endpoint = normalizeEndpoint(model.getBaseUrl());
        validateEndpoint(endpoint);

        String systemPrompt = aiPromptService.buildSystemPrompt(request);
        String upstreamBody = buildUpstreamBody(model.getModel(), systemPrompt, request);

        HttpRequest upstreamRequest = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofMinutes(5))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(upstreamBody))
                .build();

        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("Connection", "keep-alive");

        HttpResponse<InputStream> upstream = HTTP_CLIENT.send(upstreamRequest, HttpResponse.BodyHandlers.ofInputStream());

        if (upstream.statusCode() >= 400) {
            // 限制错误响应体大小，避免上游返回超大内容占满内存
            byte[] errBytes = upstream.body().readNBytes(64 * 1024);
            String errBody = new String(errBytes, java.nio.charset.StandardCharsets.UTF_8);
            log.warn("AI upstream error status={} host={}", upstream.statusCode(), URI.create(endpoint).getHost());
            response.setStatus(upstream.statusCode());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getOutputStream().write(errBody.getBytes());
            return;
        }

        try (InputStream in = upstream.body(); OutputStream out = response.getOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                out.flush();
            }
        }
    }

    private String buildUpstreamBody(String model, String systemPrompt, AiChatRequestDto request) throws Exception {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);
        root.put("stream", true);
        root.put("temperature", resolveTemperature(model));
        ObjectNode streamOptions = root.putObject("stream_options");
        streamOptions.put("include_usage", true);

        ArrayNode messages = root.putArray("messages");
        ObjectNode system = messages.addObject();
        system.put("role", "system");
        system.put("content", systemPrompt);

        for (AiChatRequestDto.AiChatMessageDto msg : request.getMessages()) {
            ObjectNode node = messages.addObject();
            node.put("role", msg.getRole());
            node.put("content", msg.getContent());
        }
        return objectMapper.writeValueAsString(root);
    }

    private double resolveTemperature(String model) {
        String normalized = model == null ? "" : model.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("kimi-k2")) {
            return 1.0;
        }
        return 0.4;
    }

    private String normalizeEndpoint(String baseUrl) {
        String trimmed = baseUrl.trim().replaceAll("/+$", "");
        if (trimmed.endsWith("/chat/completions")) {
            return trimmed;
        }
        return trimmed + "/chat/completions";
    }

    private void validateEndpoint(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(), "仅允许 HTTPS 端点");
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(), "无效的 AI 端点");
            }
            if (!isHostAllowed(host)) {
                throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(), "AI 端点不在允许列表中");
            }
            // SSRF 加固：白名单域名若解析到内网/环回/链路本地等地址一律拒绝
            // （可防止自定义域名被指向内网服务；DNS rebinding 仍建议在网关层防护）
            for (java.net.InetAddress address : java.net.InetAddress.getAllByName(host)) {
                if (address.isAnyLocalAddress()
                        || address.isLoopbackAddress()
                        || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress()
                        || address.isMulticastAddress()) {
                    throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(),
                            "AI 端点解析到受限地址");
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(), "无效的 AI 端点");
        }
    }

    private boolean isHostAllowed(String host) {
        String normalized = host.toLowerCase(Locale.ROOT);
        Set<String> allowed = aiProxyProperties.getAllowedHosts().stream()
                .map(h -> h.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        return allowed.contains(normalized)
                || allowed.stream().anyMatch(h -> normalized.endsWith("." + h));
    }
}
