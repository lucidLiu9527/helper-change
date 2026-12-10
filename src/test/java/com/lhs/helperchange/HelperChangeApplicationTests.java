package com.lhs.helperchange;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import jakarta.servlet.http.Cookie;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class HelperChangeApplicationTests {

    private Cookie authCookie;

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper mapper = new ObjectMapper();

    private String testCategoryCode;
    private Long testCategoryId;
    private Long testDocId;
    private Long testAssetId;

    @BeforeAll
    void setup() throws Exception {
        testCategoryCode = "test-" + UUID.randomUUID().toString().substring(0, 8);
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        authCookie = loginResult.getResponse().getCookie("helper_auth");
    }

    // ==================== 分类接口测试 ====================

    @Test
    @Order(1)
    @DisplayName("获取所有分类 - 应返回演示分类")
    void listCategories() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(3))))
                .andExpect(jsonPath("$.data[0].name").value("快速开始"));
    }

    @Test
    @Order(2)
    @DisplayName("获取分类树 - 应至少返回3个节点")
    void categoryTree() throws Exception {
        mockMvc.perform(get("/api/categories/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    @Order(3)
    @DisplayName("根据ID获取分类")
    void getCategoryById() throws Exception {
        mockMvc.perform(get("/api/categories/1")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.code").value("quick-start"));
    }

    @Test
    @Order(4)
    @DisplayName("新增分类")
    void createCategory() throws Exception {
        String json = String.format("{\"name\":\"测试分类\",\"code\":\"%s\"}", testCategoryCode);
        MvcResult result = mockMvc.perform(post("/api/categories")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("测试分类"))
                .andReturn();

        JsonNode node = mapper.readTree(result.getResponse().getContentAsString());
        testCategoryId = node.get("data").get("id").asLong();
        System.out.println("创建分类成功, code=" + testCategoryCode + ", ID=" + testCategoryId);
    }

    @Test
    @Order(5)
    @DisplayName("修改分类")
    void updateCategory() throws Exception {
        String json = "{\"name\":\"测试分类-已修改\"}";
        mockMvc.perform(put("/api/categories/" + testCategoryId)
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.name").value("测试分类-已修改"));
    }

    @Test
    @Order(6)
    @DisplayName("删除分类")
    void deleteCategory() throws Exception {
        mockMvc.perform(delete("/api/categories/" + testCategoryId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    // ==================== 文档接口测试 ====================

    @Test
    @Order(10)
    @DisplayName("获取所有文档 - content不为null")
    void listAllDocuments() throws Exception {
        mockMvc.perform(get("/api/documents")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$.data[0].content").exists())
                .andExpect(jsonPath("$.data[0].content", not(nullValue())))
                .andExpect(jsonPath("$.data[1].content", not(nullValue())))
                .andExpect(jsonPath("$.data[4].content", not(nullValue())));

        System.out.println("=== 文档列表测试通过: content均不为null ===");
    }

    @Test
    @Order(11)
    @DisplayName("获取单个文档 - 验证content是完整的Markdown")
    void getDocumentById() throws Exception {
        mockMvc.perform(get("/api/documents/1")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("产品简介"))
                .andExpect(jsonPath("$.data.content", containsString("# 产品简介")))
                .andExpect(jsonPath("$.data.content", containsString("## 核心特性")))
                .andExpect(jsonPath("$.data.content", not(nullValue())))
                .andExpect(jsonPath("$.data.slug").value("introduction"))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
    }

    @Test
    @Order(12)
    @DisplayName("获取空文档 - content应为空字符串")
    void getEmptyDocument() throws Exception {
        String json = "{\"categoryId\":1,\"title\":\"空文档测试\",\"slug\":\"empty-" + UUID.randomUUID().toString().substring(0, 6) + "\",\"content\":\"\"}";
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andReturn();
        Long emptyDocId = mapper.readTree(result.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(get("/api/documents/" + emptyDocId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").value(""));

        mockMvc.perform(delete("/api/documents/" + emptyDocId)
                        .cookie(authCookie))
                .andExpect(status().isOk());
    }

    @Test
    @Order(13)
    @DisplayName("获取安装文档 - 验证完整markdown内容")
    void getInstallationDocument() throws Exception {
        mockMvc.perform(get("/api/documents/2")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("安装部署"))
                .andExpect(jsonPath("$.data.content", containsString("cp .env.example")))
                .andExpect(jsonPath("$.data.content", containsString("docker compose up")));
    }

    @Test
    @Order(14)
    @DisplayName("获取首页配置文档")
    void getHomepageDocument() throws Exception {
        mockMvc.perform(get("/api/documents/4")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("首页配置"))
                .andExpect(jsonPath("$.data.content", containsString("Vue 单文件组件")));
    }

    @Test
    @Order(15)
    @DisplayName("按分类编码获取文档")
    void listByCategoryCode() throws Exception {
        mockMvc.perform(get("/api/categories/features/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].title").value("文档管理"))
                .andExpect(jsonPath("$.data[1].title").value("首页配置"));
    }

    @Test
    @Order(16)
    @DisplayName("搜索文档")
    void searchDocuments() throws Exception {
        mockMvc.perform(get("/api/documents/search")
                        .cookie(authCookie)
                        .param("keyword", "文档"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(2))))
                .andExpect(jsonPath("$.data[0].content", not(nullValue())));
    }

    @Test
    @Order(17)
    @DisplayName("搜索编辑器关键字")
    void searchEditorKeyword() throws Exception {
        mockMvc.perform(get("/api/documents/search")
                        .cookie(authCookie)
                        .param("keyword", "Milkdown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].title").value("产品简介"));
    }

    @Test
    @Order(18)
    @DisplayName("新增文档")
    void createDocument() throws Exception {
        String json = "{\"categoryId\":1,\"title\":\"测试文档\",\"slug\":\"test-doc-" + UUID.randomUUID().toString().substring(0, 6) + "\",\"content\":\"# 测试内容\"}";
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("测试文档"))
                .andExpect(jsonPath("$.data.content").value("# 测试内容"))
                .andReturn();

        JsonNode node = mapper.readTree(result.getResponse().getContentAsString());
        testDocId = node.get("data").get("id").asLong();
        System.out.println("创建文档成功, ID=" + testDocId);
    }

    @Test
    @Order(19)
    @DisplayName("修改文档")
    void updateDocument() throws Exception {
        String json = "{\"title\":\"测试文档-已修改\",\"content\":\"# 修改后的内容\"}";
        mockMvc.perform(put("/api/documents/" + testDocId)
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("测试文档-已修改"))
                .andExpect(jsonPath("$.data.content").value("# 修改后的内容"));
    }

    @Test
    @Order(20)
    @DisplayName("删除文档")
    void deleteDocument() throws Exception {
        mockMvc.perform(delete("/api/documents/" + testDocId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    // ==================== 文档资源接口测试 ====================

    @Test
    @Order(30)
    @DisplayName("获取文档资源列表")
    void listAssets() throws Exception {
        mockMvc.perform(get("/api/documents/1/assets")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @Order(31)
    @DisplayName("新增文档资源")
    void createAsset() throws Exception {
        String json = "{\"assetType\":\"IMAGE\",\"fileName\":\"test.png\",\"url\":\"/image/test.png\",\"altText\":\"测试图片\"}";
        MvcResult result = mockMvc.perform(post("/api/documents/1/assets")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.assetType").value("IMAGE"))
                .andExpect(jsonPath("$.data.url").value("/image/test.png"))
                .andReturn();

        JsonNode node = mapper.readTree(result.getResponse().getContentAsString());
        testAssetId = node.get("data").get("id").asLong();
        System.out.println("创建资源成功, ID=" + testAssetId);
    }

    @Test
    @Order(32)
    @DisplayName("获取单个资源")
    void getAssetById() throws Exception {
        mockMvc.perform(get("/api/assets/" + testAssetId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.fileName").value("test.png"));
    }

    @Test
    @Order(33)
    @DisplayName("修改资源")
    void updateAsset() throws Exception {
        String json = "{\"fileName\":\"updated.png\"}";
        mockMvc.perform(put("/api/assets/" + testAssetId)
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.fileName").value("updated.png"));
    }

    @Test
    @Order(34)
    @DisplayName("删除资源")
    void deleteAsset() throws Exception {
        mockMvc.perform(delete("/api/assets/" + testAssetId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    // ==================== 异常情况测试 ====================

    @Test
    @Order(40)
    @DisplayName("查询不存在的分类 - 应返回301")
    void getCategoryNotFound() throws Exception {
        mockMvc.perform(get("/api/categories/99999")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(301));
    }

    @Test
    @Order(41)
    @DisplayName("查询不存在的文档 - 应返回303")
    void getDocumentNotFound() throws Exception {
        mockMvc.perform(get("/api/documents/99999")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(303));
    }

    @Test
    @Order(42)
    @DisplayName("查询不存在的资源 - 应返回305")
    void getAssetNotFound() throws Exception {
        mockMvc.perform(get("/api/assets/99999")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(305));
    }

    @Test
    @Order(43)
    @DisplayName("未授权写入 - 应返回403")
    void unauthorizedWrite() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"code\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(44)
    @DisplayName("同步导出接口 - 应返回已发布文档")
    void syncExport() throws Exception {
        mockMvc.perform(get("/api/sync/guide"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }
}
