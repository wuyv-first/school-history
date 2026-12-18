package com.school.history.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 数据概览与系统配置接口回归测试。
 *
 * <p>验证三件事：权限边界（匿名 401 / 普通用户 403 / 系统配置仅超级管理员）、
 * 统计字段完整返回、配置保存后前台公开配置同步生效且非法配置键被拒绝。
 * 测试方法整体回滚，不会污染演示配置。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StatisticsConfigApiTest {

    private static final String STATISTICS_URL = "/api/admin/statistics";

    private static final String ADMIN_CONFIG_URL = "/api/admin/config";

    private static final String PUBLIC_CONFIG_URL = "/api/public/config";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("匿名访问统计与后台配置应返回 401，前台配置可直接读取")
    void anonymousAccess() throws Exception {
        mockMvc.perform(get(STATISTICS_URL)).andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get(ADMIN_CONFIG_URL)).andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get(PUBLIC_CONFIG_URL))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.siteName").exists());
    }

    @Test
    @DisplayName("普通用户访问统计与后台配置应返回 403")
    @WithMockUser(username = "guest", roles = "USER")
    void normalUserShouldBeForbidden() throws Exception {
        mockMvc.perform(get(STATISTICS_URL)).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(ADMIN_CONFIG_URL)).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("内容管理员可查看统计，但系统配置仅超级管理员可见")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void contentAdminStatisticsOnly() throws Exception {
        mockMvc.perform(get(STATISTICS_URL))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.articleTotal").isNumber())
                .andExpect(jsonPath("$.data.articlePublished").isNumber())
                .andExpect(jsonPath("$.data.categoryTotal").isNumber())
                .andExpect(jsonPath("$.data.historyEventTotal").isNumber())
                .andExpect(jsonPath("$.data.albumTotal").isNumber())
                .andExpect(jsonPath("$.data.photoTotal").isNumber())
                .andExpect(jsonPath("$.data.bannerTotal").isNumber())
                .andExpect(jsonPath("$.data.messageTotal").isNumber())
                .andExpect(jsonPath("$.data.messagePending").isNumber())
                .andExpect(jsonPath("$.data.contributionTotal").isNumber())
                .andExpect(jsonPath("$.data.contributionPending").isNumber())
                .andExpect(jsonPath("$.data.userTotal").isNumber());
        mockMvc.perform(get(ADMIN_CONFIG_URL)).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("超级管理员保存配置后前台公开配置同步更新")
    @WithMockUser(username = "admin", roles = "SUPER_ADMIN")
    void superAdminUpdateConfig() throws Exception {
        mockMvc.perform(get(ADMIN_CONFIG_URL))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.siteName").exists())
                .andExpect(jsonPath("$.data.icpNumber").exists());

        mockMvc.perform(put(ADMIN_CONFIG_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"siteName\":\"单元测试校史馆\",\"contactPhone\":\"010-12345678\"}"))
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get(PUBLIC_CONFIG_URL))
                .andExpect(jsonPath("$.data.siteName").value("单元测试校史馆"))
                .andExpect(jsonPath("$.data.contactPhone").value("010-12345678"));
    }

    @Test
    @DisplayName("保存空配置或不支持的配置键应返回业务错误")
    @WithMockUser(username = "admin", roles = "SUPER_ADMIN")
    void invalidConfigShouldFail() throws Exception {
        mockMvc.perform(put(ADMIN_CONFIG_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value(600));

        mockMvc.perform(put(ADMIN_CONFIG_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"unknownKey\":\"x\"}"))
                .andExpect(jsonPath("$.code").value(600))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不支持的配置项")));
    }
}
