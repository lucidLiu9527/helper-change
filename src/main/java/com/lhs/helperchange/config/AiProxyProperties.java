package com.lhs.helperchange.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "helper.ai")
public class AiProxyProperties {

  /**
   * 允许代理的 AI API 主机白名单，防止 SSRF。
   * 自定义 OpenAI 兼容端点需在环境变量 HELPER_AI_EXTRA_HOSTS 中追加。
   */
  private List<String> allowedHosts = new ArrayList<>(List.of(
      "api.deepseek.com",
      "open.bigmodel.cn",
      "api.moonshot.cn"
  ));
}
