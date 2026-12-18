package com.school.history.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.history.entity.Message;
import com.school.history.mapper.MessageMapper;
import com.school.history.security.LoginUser;
import com.school.history.entity.SysUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 互动模块（留言 / 投稿 / 收藏）接口回归测试。
 *
 * <p>验证四件事：匿名访问返回 401、提交后默认待审核且前台不可见、审核通过后前台可见、
 * 普通用户无法操作他人数据（403）。个人中心接口的数据归属取自 {@link LoginUser}，
 * 因此测试中手动构造登录主体而非使用 @WithMockUser。测试整体回滚，不污染演示数据。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InteractionApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MessageMapper messageMapper;

    private static final String MESSAGE_USER_URL = "/api/user/messages";

    private static final String MESSAGE_PUBLIC_URL = "/api/public/messages";

    private static final String MESSAGE_ADMIN_URL = "/api/admin/messages";

    private static final String CONTRIBUTION_USER_URL = "/api/user/contributions";

    private static final String CONTRIBUTION_PUBLIC_URL = "/api/public/contributions";

    private static final String CONTRIBUTION_ADMIN_URL = "/api/admin/contributions";

    private static final String COLLECTION_USER_URL = "/api/user/collections";

    /** 测试用普通用户ID（与演示数据中的 admin=1 区分） */
    private static final Long USER_ID = 9001L;

    /** 当前用例模拟的登录用户，每个请求都通过 post-processor 注入，避免上下文串用 */
    private LoginUser currentLoginUser;

    @AfterEach
    void clearSecurityContext() {
        currentLoginUser = null;
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("匿名访问个人中心互动接口与后台审核接口应返回 401")
    void anonymousShouldBeUnauthorized() throws Exception {
        perform(post(MESSAGE_USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"匿名留言\"}"))
                .andExpect(jsonPath("$.code").value(401));
        perform(get(COLLECTION_USER_URL)).andExpect(jsonPath("$.code").value(401));
        perform(get(MESSAGE_ADMIN_URL)).andExpect(jsonPath("$.code").value(401));
        perform(get(CONTRIBUTION_ADMIN_URL)).andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("留言提交后为待审核且前台不可见，审核通过后前台可见")
    void messageSubmitThenApprove() throws Exception {
        loginAs(USER_ID, "alumni", "USER");

        long messageId = createAndGetId(MESSAGE_USER_URL, "{\"content\":\"单元测试留言：祝母校越来越好\"}");

        // 本人可见待审核状态
        perform(get(MESSAGE_USER_URL))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].auditStatus").value(0));
        // 前台不可见
        perform(get(MESSAGE_PUBLIC_URL + "/" + messageId))
                .andExpect(jsonPath("$.code").value(404));
        perform(get(MESSAGE_PUBLIC_URL).param("keyword", "单元测试留言"))
                .andExpect(jsonPath("$.data.total").value(0));

        // 内容管理员审核通过
        loginAs(1L, "admin", "SUPER_ADMIN");
        perform(put(MESSAGE_ADMIN_URL + "/" + messageId + "/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auditStatus\":1,\"auditRemark\":\"内容合规\"}"))
                .andExpect(jsonPath("$.code").value(200));

        // 审核通过后前台可见
        perform(get(MESSAGE_PUBLIC_URL + "/" + messageId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content").value("单元测试留言：祝母校越来越好"))
                .andExpect(jsonPath("$.data.auditStatus").value(1));
        perform(get(MESSAGE_PUBLIC_URL).param("keyword", "单元测试留言"))
                .andExpect(jsonPath("$.data.total").value(1));
        // 后台按状态筛选生效
        perform(get(MESSAGE_ADMIN_URL).param("auditStatus", "1").param("keyword", "单元测试留言"))
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    @DisplayName("用户无法删除他人留言，删除自己的留言后列表不再返回")
    void messageOwnershipAndDelete() throws Exception {
        // 直接落库一条属于 admin(id=1) 的留言
        Message other = new Message();
        other.setUserId(1L);
        other.setContent("他人留言-越权测试");
        other.setAuditStatus(1);
        other.setIsDeleted(0);
        messageMapper.insert(other);

        loginAs(USER_ID, "alumni", "USER");
        // 他人留言不出现在我的列表
        perform(get(MESSAGE_USER_URL))
                .andExpect(jsonPath("$.data.total").value(0));
        // 删除他人留言返回 403
        perform(delete(MESSAGE_USER_URL + "/" + other.getId()))
                .andExpect(jsonPath("$.code").value(403));

        // 删除自己的留言成功
        long mine = createAndGetId(MESSAGE_USER_URL, "{\"content\":\"自己的留言-删除测试\"}");
        perform(delete(MESSAGE_USER_URL + "/" + mine))
                .andExpect(jsonPath("$.code").value(200));
        perform(get(MESSAGE_USER_URL))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    @DisplayName("投稿审核通过后前台可见，可选转为文章草稿并回写 articleId")
    void contributionAuditAndDraftArticle() throws Exception {
        loginAs(USER_ID, "alumni", "USER");
        long contributionId = createAndGetId(CONTRIBUTION_USER_URL,
                "{\"title\":\"单元测试投稿：八十年图书馆\",\"content\":\"1985 年图书馆搬入新馆。\","
                        + "\"contact\":\"138****0000\"}");

        // 前台不可见，本人可查且联系方式仅本人可见
        perform(get(CONTRIBUTION_PUBLIC_URL + "/" + contributionId))
                .andExpect(jsonPath("$.code").value(404));
        perform(get(CONTRIBUTION_USER_URL))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].auditStatus").value(0))
                .andExpect(jsonPath("$.data.records[0].contact").value("138****0000"));

        // 管理员审核通过并转文章草稿
        loginAs(1L, "admin", "SUPER_ADMIN");
        perform(put(CONTRIBUTION_ADMIN_URL + "/" + contributionId + "/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auditStatus\":1,\"auditRemark\":\"通过\",\"createArticle\":true,"
                                + "\"categoryId\":1}"))
                .andExpect(jsonPath("$.code").value(200));

        // 回写 articleId，且前台公开详情不返回联系方式
        String response = perform(get(CONTRIBUTION_ADMIN_URL).param("keyword", "单元测试投稿"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andReturn().getResponse().getContentAsString();
        JsonNode record = objectMapper.readTree(response).get("data").get("records").get(0);
        long articleId = record.get("articleId").asLong();
        perform(get("/api/public/articles/" + articleId))
                .andExpect(jsonPath("$.code").value(404));
        perform(get(CONTRIBUTION_PUBLIC_URL + "/" + contributionId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.auditStatus").value(1))
                .andExpect(jsonPath("$.data.contact").value(org.hamcrest.Matchers.nullValue()));

        // 转草稿缺少分类时返回参数错误
        long another = createAndGetId(CONTRIBUTION_USER_URL,
                "{\"title\":\"单元测试投稿：无分类\",\"content\":\"正文\"}");
        perform(put(CONTRIBUTION_ADMIN_URL + "/" + another + "/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auditStatus\":1,\"createArticle\":true}"))
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("用户无法删除他人投稿，且已通过的投稿本人不可删除")
    void contributionOwnershipAndDeleteRule() throws Exception {
        loginAs(USER_ID, "alumni", "USER");
        long contributionId = createAndGetId(CONTRIBUTION_USER_URL,
                "{\"title\":\"单元测试投稿：归属校验\",\"content\":\"正文内容\"}");

        // 其他用户删除返回 403
        loginAs(USER_ID + 1, "other", "USER");
        perform(delete(CONTRIBUTION_USER_URL + "/" + contributionId))
                .andExpect(jsonPath("$.code").value(403));
        perform(get(CONTRIBUTION_USER_URL))
                .andExpect(jsonPath("$.data.total").value(0));

        // 审核通过后本人也不能删除
        loginAs(1L, "admin", "SUPER_ADMIN");
        perform(put(CONTRIBUTION_ADMIN_URL + "/" + contributionId + "/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auditStatus\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        loginAs(USER_ID, "alumni", "USER");
        perform(delete(CONTRIBUTION_USER_URL + "/" + contributionId))
                .andExpect(jsonPath("$.code").value(600));

        // 待审核的投稿可以删除
        long pending = createAndGetId(CONTRIBUTION_USER_URL,
                "{\"title\":\"单元测试投稿：待审核删除\",\"content\":\"正文内容\"}");
        perform(delete(CONTRIBUTION_USER_URL + "/" + pending))
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @DisplayName("收藏幂等、按类型筛选、取消后可再次收藏")
    void collectionAddCancelAndRevive() throws Exception {
        loginAs(USER_ID, "alumni", "USER");

        long firstId = createAndGetId(COLLECTION_USER_URL, "{\"targetType\":\"ARTICLE\",\"targetId\":1}");
        // 重复收藏幂等，返回同一条记录
        long secondId = createAndGetId(COLLECTION_USER_URL, "{\"targetType\":\"ARTICLE\",\"targetId\":1}");
        org.junit.jupiter.api.Assertions.assertEquals(firstId, secondId);

        perform(get(COLLECTION_USER_URL))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].targetTitle").isNotEmpty());
        perform(get(COLLECTION_USER_URL + "/check")
                        .param("targetType", "ARTICLE").param("targetId", "1"))
                .andExpect(jsonPath("$.data").value(true));

        // 按类型筛选：PHOTO 类型下无数据
        perform(get(COLLECTION_USER_URL).param("targetType", "PHOTO"))
                .andExpect(jsonPath("$.data.total").value(0));

        // 取消收藏后可再次收藏（复活原记录）
        perform(delete(COLLECTION_USER_URL + "/" + firstId))
                .andExpect(jsonPath("$.code").value(200));
        perform(get(COLLECTION_USER_URL + "/check")
                        .param("targetType", "ARTICLE").param("targetId", "1"))
                .andExpect(jsonPath("$.data").value(false));
        long reviveId = createAndGetId(COLLECTION_USER_URL, "{\"targetType\":\"ARTICLE\",\"targetId\":1}");
        org.junit.jupiter.api.Assertions.assertEquals(firstId, reviveId);
        perform(get(COLLECTION_USER_URL))
                .andExpect(jsonPath("$.data.total").value(1));
    }

    @Test
    @DisplayName("收藏无法取消他人记录，且不能收藏未发布内容")
    void collectionOwnershipAndHiddenTarget() throws Exception {
        loginAs(USER_ID, "alumni", "USER");
        long collectionId = createAndGetId(COLLECTION_USER_URL, "{\"targetType\":\"EVENT\",\"targetId\":1}");

        loginAs(USER_ID + 1, "other", "USER");
        perform(delete(COLLECTION_USER_URL + "/" + collectionId))
                .andExpect(jsonPath("$.code").value(403));

        // 文章 3 为草稿，前台不可见，收藏按不存在处理
        perform(post(COLLECTION_USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"ARTICLE\",\"targetId\":3}"))
                .andExpect(jsonPath("$.code").value(404));
        // 图片收藏正常
        perform(post(COLLECTION_USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"PHOTO\",\"targetId\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        perform(get(COLLECTION_USER_URL))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].targetType").value("PHOTO"));
    }

    @Test
    @DisplayName("必填项缺失、类型非法、分页参数非法均返回参数错误")
    void invalidParamShouldReturn400() throws Exception {
        loginAs(USER_ID, "alumni", "USER");
        // 留言内容为空
        perform(post(MESSAGE_USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"  \"}"))
                .andExpect(jsonPath("$.code").value(400));
        // 投稿缺标题
        perform(post(CONTRIBUTION_USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"正文\"}"))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不能为空")));
        // 收藏类型非法
        perform(post(COLLECTION_USER_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":1}"))
                .andExpect(jsonPath("$.code").value(400));
        // 审核结果越界
        loginAs(1L, "admin", "SUPER_ADMIN");
        perform(put(MESSAGE_ADMIN_URL + "/1/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auditStatus\":3}"))
                .andExpect(jsonPath("$.code").value(400));
        // 分页参数非法
        perform(get(MESSAGE_PUBLIC_URL).param("pageNum", "0"))
                .andExpect(jsonPath("$.code").value(400));
    }

    /**
     * 构造并写入登录主体（个人中心接口依赖 LoginUser 中的 userId 做数据归属判断）。
     */
    private void loginAs(Long userId, String username, String... roles) {
        SysUser sysUser = new SysUser();
        sysUser.setId(userId);
        sysUser.setUsername(username);
        sysUser.setPassword("{noop}test");
        sysUser.setNickname(username + "昵称");
        sysUser.setStatus(1);

        LoginUser loginUser = new LoginUser(sysUser, java.util.List.of(roles));
        currentLoginUser = loginUser;
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * 以当前模拟登录用户发起请求；未登录时按匿名请求处理。
     */
    private ResultActions perform(MockHttpServletRequestBuilder builder) throws Exception {
        return currentLoginUser == null ? mockMvc.perform(builder) : mockMvc.perform(builder.with(user(currentLoginUser)));
    }

    /**
     * 发送新增请求并解析返回的主键。
     */
    private long createAndGetId(String url, String body) throws Exception {
        String response = perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("data").asLong();
    }
}
