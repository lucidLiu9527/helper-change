package com.lhs.helperchange.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CollaborationControllerTest {

    private static final long DOC_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper mapper = new ObjectMapper();
    private Cookie authCookie;

    @BeforeAll
    void login() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        authCookie = loginResult.getResponse().getCookie("helper_auth");
    }

    @Test
    void commentsAreStoredOnServerAndCanBeResolved() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/documents/" + DOC_ID + "/comments")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"上线前补充权限说明\",\"userName\":\"测试协作者\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.docId").value((int) DOC_ID))
                .andExpect(jsonPath("$.data.text").value("上线前补充权限说明"))
                .andExpect(jsonPath("$.data.userName").value("测试协作者"))
                .andExpect(jsonPath("$.data.resolved").value(false))
                .andExpect(jsonPath("$.data.createdAt", not(nullValue())))
                .andReturn();

        long commentId = mapper.readTree(created.getResponse().getContentAsString())
                .get("data")
                .get("id")
                .asLong();

        mockMvc.perform(get("/api/documents/" + DOC_ID + "/comments")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].id").value((int) commentId));

        mockMvc.perform(put("/api/documents/" + DOC_ID + "/comments/" + commentId + "/resolved")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolved\":true,\"userName\":\"复核人\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resolved").value(true))
                .andExpect(jsonPath("$.data.resolvedBy").value("复核人"))
                .andExpect(jsonPath("$.data.resolvedAt", not(nullValue())));

        mockMvc.perform(put("/api/documents/" + DOC_ID + "/comments/" + commentId + "/resolved")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolved\":false,\"userName\":\"复核人\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resolved").value(false))
                .andExpect(jsonPath("$.data.resolvedBy", nullValue()))
                .andExpect(jsonPath("$.data.resolvedAt", nullValue()));

        mockMvc.perform(delete("/api/documents/" + DOC_ID + "/comments/" + commentId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void snapshotsStoreCompleteContentWithMetadata() throws Exception {
        String content = "# 快照测试\n\n这是完整 Markdown 内容。";

        MvcResult created = mockMvc.perform(post("/api/documents/" + DOC_ID + "/snapshots")
                        .cookie(authCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label": "发布前快照",
                                  "docTitle": "资产功能",
                                  "content": "# 快照测试\\n\\n这是完整 Markdown 内容。",
                                  "userName": "测试协作者"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.docId").value((int) DOC_ID))
                .andExpect(jsonPath("$.data.label").value("发布前快照"))
                .andExpect(jsonPath("$.data.content").value(content))
                .andExpect(jsonPath("$.data.contentLength").value(content.length()))
                .andExpect(jsonPath("$.data.contentHash", not(nullValue())))
                .andReturn();

        JsonNode snapshot = mapper.readTree(created.getResponse().getContentAsString()).get("data");
        long snapshotId = snapshot.get("id").asLong();

        mockMvc.perform(get("/api/documents/" + DOC_ID + "/snapshots")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].id").value((int) snapshotId))
                .andExpect(jsonPath("$.data[0].content").value(content));

        mockMvc.perform(delete("/api/documents/" + DOC_ID + "/snapshots/" + snapshotId)
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }
}
