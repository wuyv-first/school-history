package com.school.history.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 文章资讯模块接口回归测试。
 *
 * <p>验证三件事：权限注解生效（匿名 403）、内容管理员可完成完整 CRUD、参数校验与业务校验返回正确业务码。
 * 测试方法整体回滚（{@code @Transactional}），不会污染演示数据。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ArticleAdminApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String ADMIN_URL = "/api/admin/articles";

    private static final String PUBLIC_URL = "/api/public/articles";

    @Test
    @DisplayName("匿名访问后台文章接口应返回 401")
    void anonymousShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get(ADMIN_URL))
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("普通用户访问后台文章接口应返回 403")
    @WithMockUser(username = "guest", roles = "USER")
    void normalUserShouldBeForbidden() throws Exception {
        mockMvc.perform(get(ADMIN_URL))
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("内容管理员可完成新增-编辑-状态切换-逻辑删除全流程")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void contentAdminCanManageArticle() throws Exception {
        String createBody = """
                {
                  "title": "单元测试文章",
                  "categoryId": 1,
                  "summary": "测试摘要",
                  "content": "测试正文内容",
                  "status": 0
                }
                """;
        String createResponse = mockMvc.perform(post(ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(createResponse);
        long articleId = created.get("data").asLong();

        // 草稿状态下前台不可见（业务码 404）
        mockMvc.perform(get(PUBLIC_URL + "/" + articleId))
                .andExpect(jsonPath("$.code").value(404));

        // 切换为已发布后前台可见，且作者自动填充为当前操作人
        mockMvc.perform(put(ADMIN_URL + "/" + articleId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(PUBLIC_URL + "/" + articleId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("单元测试文章"))
                .andExpect(jsonPath("$.data.author").value("contentAdmin"))
                .andExpect(jsonPath("$.data.viewCount").value(1));

        // 编辑
        mockMvc.perform(put(ADMIN_URL + "/" + articleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"单元测试文章-已修改\",\"categoryId\":1,"
                                + "\"content\":\"修改后的正文\",\"status\":1,\"isTop\":1}"))
                .andExpect(jsonPath("$.code").value(200));

        // 逻辑删除后前台不可见
        mockMvc.perform(delete(ADMIN_URL + "/" + articleId))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(PUBLIC_URL + "/" + articleId))
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("缺少必填字段应返回参数错误")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void invalidParamShouldReturn400() throws Exception {
        mockMvc.perform(post(ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryId\":1,\"status\":0}"))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不能为空")));
    }

    @Test
    @DisplayName("分类下存在文章时禁止删除分类")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void deleteCategoryWithArticlesShouldFail() throws Exception {
        mockMvc.perform(delete("/api/admin/categories/1"))
                .andExpect(jsonPath("$.code").value(600));
    }

    @Test
    @DisplayName("前台文章列表支持关键词与分类筛选")
    void publicListSupportsFilter() throws Exception {
        mockMvc.perform(get(PUBLIC_URL).param("categoryId", "1").param("keyword", "建校"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.pageNum").value(1));
    }
}
