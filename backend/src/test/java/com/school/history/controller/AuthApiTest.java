package com.school.history.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 鉴权与安全模块接口回归测试。
 *
 * <p>覆盖验收标准：登录成功返回 token、密码错误提示正确、无效 token 返回 401、
 * 注册默认 USER 角色、角色越权返回 403。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthApiTest {

    private static final String LOGIN_URL = "/api/public/auth/login";

    private static final String REGISTER_URL = "/api/public/auth/register";

    private static final String PROFILE_URL = "/api/user/profile";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 调用登录接口并返回 token。
     */
    private String login(String username, String password) throws Exception {
        String body = "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
        String response = mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        return node.path("data").path("token").asText();
    }

    @Test
    @DisplayName("超级管理员登录成功，返回 token、角色与权限码")
    void adminLoginShouldReturnToken() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(greaterThan(0)))
                .andExpect(jsonPath("$.data.userInfo.roles", hasItem("SUPER_ADMIN")))
                .andExpect(jsonPath("$.data.userInfo.permissions", hasItem("admin:user:list")));
    }

    @Test
    @DisplayName("密码错误返回 401 且提示正确")
    void wrongPasswordShouldReturn401() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-password\"}"))
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    @DisplayName("无效 token 访问受保护接口返回 401")
    void invalidTokenShouldReturn401() throws Exception {
        mockMvc.perform(get(PROFILE_URL).header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.value"))
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("携带有效 token 可访问个人中心并拿到本人信息")
    void validTokenShouldAccessProfile() throws Exception {
        String token = login("admin", "123456");
        mockMvc.perform(get(PROFILE_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.roles", hasItem("SUPER_ADMIN")));
    }

    @Test
    @DisplayName("注册用户默认获得 USER 角色，且无法访问管理接口")
    void registeredUserShouldHaveUserRole() throws Exception {
        String username = "test" + System.currentTimeMillis() % 1000000;
        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\","
                                + "\"nickname\":\"测试校友\"}"))
                .andExpect(jsonPath("$.code").value(200));

        String token = login(username, "123456");
        mockMvc.perform(get(PROFILE_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.data.roles", hasItem("USER")));

        // USER 角色越权访问管理接口应被拦截（403）
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("重复注册同名用户返回参数错误")
    void duplicateRegisterShouldFail() throws Exception {
        mockMvc.perform(post(REGISTER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\",\"nickname\":\"重复账号\"}"))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(containsString("用户名已被注册")));
    }

    @Test
    @DisplayName("超级管理员可查询用户分页与权限树")
    void adminCanQueryUsersAndPermissions() throws Exception {
        String token = login("admin", "123456");
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(greaterThan(0)))
                .andExpect(jsonPath("$.data.records[0].roleNames").isArray());
        mockMvc.perform(get("/api/admin/permissions/tree").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    @DisplayName("公开接口无需 token 即可访问")
    void publicApiShouldBeOpen() throws Exception {
        mockMvc.perform(get("/api/public/articles"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/api/public/categories"))
                .andExpect(jsonPath("$.code").value(200));
    }
}
