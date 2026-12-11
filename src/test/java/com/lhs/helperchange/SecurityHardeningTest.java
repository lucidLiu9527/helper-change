package com.lhs.helperchange;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.lhs.helperchange.mapper.SiteSettingMapper;
import com.lhs.helperchange.service.SiteSettingService;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 安全加固回归测试（对应 SECURITY_AUDIT.md 中 P1 修复项）。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SecurityHardeningTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SiteSettingService siteSettingService;

    @Autowired
    private SiteSettingMapper siteSettingMapper;

    private Cookie authCookie;

    @BeforeAll
    void login() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        authCookie = result.getResponse().getCookie("helper_auth");
    }

    // ==================== 首屏文档：草稿不得公开 ====================

    @Test
    @DisplayName("公开列表只返回已发布首屏文档，登录后可看到草稿")
    void draftHiddenFromPublicList() throws Exception {
        String slug = "draft-" + UUID.randomUUID().toString().substring(0, 8);
        MvcResult created = mockMvc.perform(post("/api/homepage/documents")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"草稿测试\",\"slug\":\"" + slug + "\","
                                + "\"filePath\":\"footer/docs/" + slug + ".md\","
                                + "\"content\":\"secret-draft\",\"status\":\"DRAFT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        long id = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(created.getResponse().getContentAsString()).get("data").get("id").asLong();

        // 匿名：列表不含草稿
        mockMvc.perform(get("/api/homepage/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[*].slug", not(org.hamcrest.Matchers.hasItem(slug))));

        // 登录：列表可见
        mockMvc.perform(get("/api/homepage/documents").cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].slug", org.hamcrest.Matchers.hasItem(slug)));

        mockMvc.perform(delete("/api/homepage/documents/" + id).cookie(authCookie))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("匿名读取草稿详情应返回不存在")
    void draftDetailHiddenFromPublic() throws Exception {
        String slug = "draft-detail-" + UUID.randomUUID().toString().substring(0, 8);
        MvcResult created = mockMvc.perform(post("/api/homepage/documents")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"草稿详情测试\",\"slug\":\"" + slug + "\","
                                + "\"filePath\":\"footer/docs/" + slug + ".md\","
                                + "\"content\":\"secret\",\"status\":\"DRAFT\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long id = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(created.getResponse().getContentAsString()).get("data").get("id").asLong();

        // 匿名：按 slug 读取草稿 → 308 不存在
        mockMvc.perform(get("/api/homepage/documents/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(308));

        mockMvc.perform(delete("/api/homepage/documents/" + id).cookie(authCookie))
                .andExpect(status().isOk());
    }

    // ==================== 站点配置：公开白名单 ====================

    @Test
    @DisplayName("公开配置接口不返回白名单之外的配置项")
    void nonWhitelistedSettingHidden() throws Exception {
        String key = "internal_test_" + UUID.randomUUID().toString().substring(0, 8);
        siteSettingService.update(key, "secret-value");
        try {
            mockMvc.perform(get("/api/settings"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data[*].settingKey", not(org.hamcrest.Matchers.hasItem(key))))
                    // 白名单字段仍正常返回
                    .andExpect(jsonPath("$.data[*].settingKey", org.hamcrest.Matchers.hasItem("site_title")));
        } finally {
            var setting = siteSettingService.getByKey(key);
            if (setting != null) {
                siteSettingMapper.deleteById(setting.getId());
            }
        }
    }

    // ==================== 路径安全 ====================

    @Test
    @DisplayName("首屏文档 filePath 路径穿越应被拒绝")
    void homepageDocPathTraversalRejected() throws Exception {
        mockMvc.perform(post("/api/homepage/documents")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"穿越测试\",\"slug\":\"traversal-" + UUID.randomUUID().toString().substring(0, 6) + "\","
                                + "\"filePath\":\"../../pom.xml\",\"content\":\"evil\",\"status\":\"DRAFT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(210));
    }

    // ==================== CSRF / 来源校验 ====================

    @Test
    @DisplayName("带非法 Origin 的写请求应被拒绝")
    void crossSiteWriteRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", "http://evil.example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("白名单来源的写请求可通过来源校验")
    void trustedOriginWriteAllowed() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", "http://localhost:3000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    // ==================== 未登录访问管理接口 ====================

    @Test
    @DisplayName("未登录写管理接口应被拒绝")
    void unauthenticatedWriteRejected() throws Exception {
        mockMvc.perform(post("/api/homepage/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"slug\":\"x\",\"filePath\":\"x.md\"}"))
                .andExpect(status().isForbidden());
    }
}
