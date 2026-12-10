package com.lhs.helperchange.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lhs.helperchange.entity.BuildRecord;
import com.lhs.helperchange.service.BuildRecordService;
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
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Transactional   // 每个测试方法结束自动回滚，不往开发库留种子数据
class BuildRecordControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BuildRecordService buildRecordService;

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
    void listExcludesLogTextButDetailIncludesIt() throws Exception {
        BuildRecord rec = buildRecordService.start("测试触发人");
        buildRecordService.markSuccess(rec.getId(), 3, 1234L, "第一行\n第二行\n第三行");

        // 列表：包含该记录、状态正确，且 items 不含 logText
        MvcResult listResult = mockMvc.perform(get("/api/build/records?limit=50&offset=0")
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        JsonNode items = mapper.readTree(listResult.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("data").get("items");
        JsonNode ours = null;
        for (JsonNode item : items) {
            if (item.get("id").asLong() == rec.getId()) {
                ours = item;
                break;
            }
        }
        assertNotNull(ours, "列表中应包含刚写入的记录");
        assertEquals("SUCCESS", ours.get("status").asText());
        assertEquals("测试触发人", ours.get("triggeredBy").asText());
        assertEquals(3, ours.get("logLineCount").asInt());
        assertNull(ours.get("logText"), "列表摘要不应返回完整日志");

        // 详情：含完整日志
        mockMvc.perform(get("/api/build/records/" + rec.getId())
                        .cookie(authCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(rec.getId().intValue()))
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.logText").value("第一行\n第二行\n第三行"));
    }
}
