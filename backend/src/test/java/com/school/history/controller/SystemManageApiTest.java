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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 系统管理模块接口回归测试。
 *
 * <p>覆盖验收标准：角色分配生效、禁用账号无法登录、越权访问返回 403，
 * 以及超级管理员角色不可删除/禁用/改权限等保护规则。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SystemManageApiTest {

    private static final String ROLE_URL = "/api/admin/roles";

    private static final String PERMISSION_URL = "/api/admin/permissions";

    private static final String USER_URL = "/api/admin/users";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("超级管理员角色不可删除、不可禁用、权限不可修改")
    @WithMockUser(username = "superAdmin", roles = "SUPER_ADMIN")
    void superAdminRoleShouldBeProtected() throws Exception {
        mockMvc.perform(delete(ROLE_URL + "/1"))
                .andExpect(jsonPath("$.code").value(600))
                .andExpect(jsonPath("$.message").value(containsString("不可删除")));

        mockMvc.perform(put(ROLE_URL + "/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":0}"))
                .andExpect(jsonPath("$.code").value(600))
                .andExpect(jsonPath("$.message").value(containsString("不可禁用")));

        mockMvc.perform(put(ROLE_URL + "/1/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[1]}"))
                .andExpect(jsonPath("$.code").value(600))
                .andExpect(jsonPath("$.message").value(containsString("不可修改")));
    }

    @Test
    @DisplayName("角色新增、权限分配生效并可回显，未被用户绑定时可删除")
    @WithMockUser(username = "superAdmin", roles = "SUPER_ADMIN")
    void roleCreateAndAssignPermissions() throws Exception {
        String createBody = "{\"roleCode\":\"AUDIT_ADMIN\",\"roleName\":\"审核管理员\","
                + "\"description\":\"审核专用\",\"sort\":4,\"status\":1}";
        String created = mockMvc.perform(post(ROLE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long roleId = objectMapper.readTree(created).path("data").asLong();

        // 角色编码重复应被拒绝
        mockMvc.perform(post(ROLE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(containsString("角色编码已存在")));

        // 分配权限（数据概览 + 内容管理目录）
        mockMvc.perform(put(ROLE_URL + "/" + roleId + "/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[1,2]}"))
                .andExpect(jsonPath("$.code").value(200));

        // 回显：permissionIds 数量为 2，说明授权已生效
        mockMvc.perform(get(ROLE_URL).param("keyword", "AUDIT_ADMIN"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].permissionIds.length()").value(2));

        mockMvc.perform(delete(ROLE_URL + "/" + roleId))
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("角色下存在用户时禁止删除")
    @WithMockUser(username = "superAdmin", roles = "SUPER_ADMIN")
    void roleWithUsersCannotBeDeleted() throws Exception {
        String created = mockMvc.perform(post(ROLE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"TEMP_ROLE\",\"roleName\":\"临时角色\",\"status\":1}"))
                .andReturn().getResponse().getContentAsString();
        long roleId = objectMapper.readTree(created).path("data").asLong();

        String username = "sys" + System.currentTimeMillis() % 1000000;
        mockMvc.perform(post(USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\","
                                + "\"nickname\":\"系统测试\",\"status\":1,\"roleIds\":[" + roleId + "]}"))
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(delete(ROLE_URL + "/" + roleId))
                .andExpect(jsonPath("$.code").value(600))
                .andExpect(jsonPath("$.message").value(containsString("无法删除")));
    }

    @Test
    @DisplayName("禁用账号后无法登录")
    @WithMockUser(username = "superAdmin", roles = "SUPER_ADMIN")
    void disabledUserCannotLogin() throws Exception {
        String username = "ban" + System.currentTimeMillis() % 1000000;
        String created = mockMvc.perform(post(USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\","
                                + "\"nickname\":\"待禁用\",\"status\":1,\"roleIds\":[3]}"))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(created).path("data").asLong();

        // 禁用前可正常登录
        mockMvc.perform(post("/api/public/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(put(USER_URL + "/" + userId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":0}"))
                .andExpect(jsonPath("$.code").value(200));

        // 禁用后登录被拒
        mockMvc.perform(post("/api/public/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value(containsString("禁用")));
    }

    @Test
    @DisplayName("权限新增、标识唯一、状态切换与删除保护")
    @WithMockUser(username = "superAdmin", roles = "SUPER_ADMIN")
    void permissionCrud() throws Exception {
        String body = "{\"parentId\":0,\"permName\":\"测试权限\",\"permCode\":\"admin:test:demo\","
                + "\"permType\":3,\"sort\":99,\"status\":1}";
        String created = mockMvc.perform(post(PERMISSION_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        long permissionId = objectMapper.readTree(created).path("data").asLong();

        // 权限标识重复
        mockMvc.perform(post(PERMISSION_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(containsString("权限标识已存在")));

        // 存在子权限的目录不可删除（2 号「内容管理」）
        mockMvc.perform(delete(PERMISSION_URL + "/2"))
                .andExpect(jsonPath("$.code").value(600))
                .andExpect(jsonPath("$.message").value(containsString("子权限")));

        // 状态切换与分页查询
        mockMvc.perform(put(PERMISSION_URL + "/" + permissionId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":0}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(PERMISSION_URL).param("keyword", "admin:test:demo"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.records[0].status").value(0));

        mockMvc.perform(delete(PERMISSION_URL + "/" + permissionId))
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("内容管理员访问系统管理接口返回 403")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void contentAdminShouldBeForbidden() throws Exception {
        mockMvc.perform(get(ROLE_URL)).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(PERMISSION_URL)).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(USER_URL)).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("用户分页与角色分配接口可用")
    @WithMockUser(username = "superAdmin", roles = "SUPER_ADMIN")
    void userPageAndAssignRoles() throws Exception {
        String username = "asg" + System.currentTimeMillis() % 1000000;
        String created = mockMvc.perform(post(USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\","
                                + "\"nickname\":\"分配测试\",\"status\":1,\"roleIds\":[3]}"))
                .andReturn().getResponse().getContentAsString();
        long userId = objectMapper.readTree(created).path("data").asLong();

        mockMvc.perform(put(USER_URL + "/" + userId + "/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleIds\":[2]}"))
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get(USER_URL).param("keyword", username))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].roleNames[0]").value("内容管理员"));

        JsonNode page = objectMapper.readTree(mockMvc.perform(get(USER_URL))
                .andReturn().getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(page.path("data").path("total").asLong() > 0);
        org.junit.jupiter.api.Assertions.assertTrue(page.path("data").path("pageSize").asLong() > 0);
    }
}
