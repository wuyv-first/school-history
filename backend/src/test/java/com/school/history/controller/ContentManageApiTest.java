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
 * 内容管理模块（大事记 / 相册 / 照片 / 轮播图）接口回归测试。
 *
 * <p>验证四件事：权限注解生效（匿名 401、普通用户 403）、内容管理员可完成完整 CRUD、
 * 前台查不到隐藏数据、分页与参数校验生效。测试方法整体回滚，不会污染演示数据。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ContentManageApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String EVENT_ADMIN_URL = "/api/admin/history-events";

    private static final String EVENT_PUBLIC_URL = "/api/public/history-events";

    private static final String ALBUM_ADMIN_URL = "/api/admin/albums";

    private static final String ALBUM_PUBLIC_URL = "/api/public/albums";

    private static final String PHOTO_ADMIN_URL = "/api/admin/photos";

    private static final String PHOTO_PUBLIC_URL = "/api/public/photos";

    private static final String BANNER_ADMIN_URL = "/api/admin/banners";

    private static final String BANNER_PUBLIC_URL = "/api/public/banners";

    @Test
    @DisplayName("匿名访问内容管理后台接口应返回 401")
    void anonymousShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get(EVENT_ADMIN_URL)).andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get(ALBUM_ADMIN_URL)).andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get(PHOTO_ADMIN_URL)).andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(get(BANNER_ADMIN_URL)).andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("普通用户访问内容管理后台接口应返回 403")
    @WithMockUser(username = "guest", roles = "USER")
    void normalUserShouldBeForbidden() throws Exception {
        mockMvc.perform(get(EVENT_ADMIN_URL)).andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(get(BANNER_ADMIN_URL)).andExpect(jsonPath("$.code").value(403));
    }

    @Test
    @DisplayName("大事记：新增隐藏事件前台不可见，切换展示后可见，编辑与逻辑删除生效")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void historyEventFullLifecycle() throws Exception {
        String body = """
                {"year":1958,"month":9,"title":"单元测试大事记","description":"测试描述","sort":1,"status":0}
                """;
        long eventId = createAndGetId(EVENT_ADMIN_URL, body);

        // 隐藏状态下前台详情不可见，后台可按关键词查到
        mockMvc.perform(get(EVENT_PUBLIC_URL + "/" + eventId))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(get(EVENT_ADMIN_URL).param("keyword", "单元测试大事记"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].status").value(0));

        // 切换为展示后前台可见，年份与排序字段正确
        mockMvc.perform(put(EVENT_ADMIN_URL + "/" + eventId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(EVENT_PUBLIC_URL + "/" + eventId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("单元测试大事记"))
                .andExpect(jsonPath("$.data.year").value(1958))
                .andExpect(jsonPath("$.data.month").value(9));
        mockMvc.perform(get(EVENT_PUBLIC_URL).param("year", "1958").param("keyword", "单元测试大事记"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1));

        // 编辑
        mockMvc.perform(put(EVENT_ADMIN_URL + "/" + eventId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":1958,\"month\":10,\"title\":\"单元测试大事记-已修改\","
                                + "\"sort\":2,\"status\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(EVENT_PUBLIC_URL + "/" + eventId))
                .andExpect(jsonPath("$.data.title").value("单元测试大事记-已修改"))
                .andExpect(jsonPath("$.data.month").value(10));

        // 逻辑删除后前台不可见
        mockMvc.perform(delete(EVENT_ADMIN_URL + "/" + eventId))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(EVENT_PUBLIC_URL + "/" + eventId))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(get(EVENT_ADMIN_URL).param("keyword", "单元测试大事记"))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    @DisplayName("相册与照片：归属校验、隐藏联动下架、相册有照片时禁止删除")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void albumAndPhotoLifecycle() throws Exception {
        long albumId = createAndGetId(ALBUM_ADMIN_URL,
                "{\"name\":\"单元测试相册\",\"description\":\"测试相册\",\"sort\":1,\"status\":1}");
        long photoId = createAndGetId(PHOTO_ADMIN_URL,
                "{\"albumId\":" + albumId + ",\"title\":\"单元测试照片\","
                        + "\"imageUrl\":\"/uploads/demo/photo-test.jpg\",\"shootYear\":1985,"
                        + "\"sort\":1,\"status\":1}");

        // 前台相册详情带照片数，照片详情回填相册名称
        mockMvc.perform(get(ALBUM_PUBLIC_URL + "/" + albumId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.photoCount").value(1));
        mockMvc.perform(get(PHOTO_PUBLIC_URL).param("albumId", String.valueOf(albumId)))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].albumName").value("单元测试相册"));
        mockMvc.perform(get(PHOTO_PUBLIC_URL + "/" + photoId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.albumName").value("单元测试相册"));

        // 相册下存在照片时禁止删除（业务码 600）
        mockMvc.perform(delete(ALBUM_ADMIN_URL + "/" + albumId))
                .andExpect(jsonPath("$.code").value(600));

        // 隐藏相册后，相册与其下照片对前台整体下架，但后台仍可查到
        mockMvc.perform(put(ALBUM_ADMIN_URL + "/" + albumId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":0}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(ALBUM_PUBLIC_URL + "/" + albumId))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(get(PHOTO_PUBLIC_URL + "/" + photoId))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(get(PHOTO_PUBLIC_URL).param("albumId", String.valueOf(albumId)))
                .andExpect(jsonPath("$.data.total").value(0));
        mockMvc.perform(get(PHOTO_ADMIN_URL).param("albumId", String.valueOf(albumId)))
                .andExpect(jsonPath("$.data.total").value(1));

        // 恢复展示并切换照片状态，验证照片级状态切换同样生效
        mockMvc.perform(put(ALBUM_ADMIN_URL + "/" + albumId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(put(PHOTO_ADMIN_URL + "/" + photoId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":0}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(PHOTO_PUBLIC_URL + "/" + photoId))
                .andExpect(jsonPath("$.code").value(404));

        // 编辑照片后删除，再删除相册可成功
        mockMvc.perform(put(PHOTO_ADMIN_URL + "/" + photoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"albumId\":" + albumId + ",\"title\":\"单元测试照片-已修改\","
                                + "\"imageUrl\":\"/uploads/demo/photo-test.jpg\",\"sort\":3,\"status\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(delete(PHOTO_ADMIN_URL + "/" + photoId))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(delete(ALBUM_ADMIN_URL + "/" + albumId))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(ALBUM_PUBLIC_URL + "/" + albumId))
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @DisplayName("照片新增时相册不存在应返回参数错误")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void createPhotoWithMissingAlbumShouldFail() throws Exception {
        mockMvc.perform(post(PHOTO_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"albumId\":999999,\"title\":\"孤立照片\","
                                + "\"imageUrl\":\"/uploads/demo/photo-x.jpg\",\"status\":1}"))
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("轮播图：新增后前台可见并支持分页，隐藏后前台不可见，删除生效")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void bannerFullLifecycle() throws Exception {
        long bannerId = createAndGetId(BANNER_ADMIN_URL,
                "{\"title\":\"单元测试轮播\",\"imageUrl\":\"/uploads/demo/banner-test.jpg\","
                        + "\"linkUrl\":\"/articles/1\",\"sort\":1,\"status\":1}");

        // 前台列表可分页，每页 1 条
        mockMvc.perform(get(BANNER_PUBLIC_URL).param("keyword", "单元测试轮播").param("pageSize", "1"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(1))
                .andExpect(jsonPath("$.data.records.length()").value(1));
        mockMvc.perform(get(BANNER_PUBLIC_URL + "/" + bannerId))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.linkUrl").value("/articles/1"));

        // 编辑后隐藏，前台不可见
        mockMvc.perform(put(BANNER_ADMIN_URL + "/" + bannerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"单元测试轮播-已修改\",\"imageUrl\":\"/uploads/demo/banner-test.jpg\","
                                + "\"sort\":2,\"status\":1}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(BANNER_PUBLIC_URL + "/" + bannerId))
                .andExpect(jsonPath("$.data.title").value("单元测试轮播-已修改"));
        mockMvc.perform(put(BANNER_ADMIN_URL + "/" + bannerId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":0}"))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(BANNER_PUBLIC_URL + "/" + bannerId))
                .andExpect(jsonPath("$.code").value(404));

        mockMvc.perform(delete(BANNER_ADMIN_URL + "/" + bannerId))
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get(BANNER_ADMIN_URL).param("keyword", "单元测试轮播"))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    @DisplayName("缺少必填字段或状态值越界应返回参数错误")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void invalidParamShouldReturn400() throws Exception {
        // 缺少标题
        mockMvc.perform(post(EVENT_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":1958,\"status\":1}"))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不能为空")));

        // 状态越界
        mockMvc.perform(post(BANNER_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"非法状态\",\"imageUrl\":\"/uploads/demo/banner-x.jpg\",\"status\":3}"))
                .andExpect(jsonPath("$.code").value(400));

        // 月份越界
        mockMvc.perform(post(EVENT_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":1958,\"month\":13,\"title\":\"非法月份\",\"status\":1}"))
                .andExpect(jsonPath("$.code").value(400));

        // 分页参数非法
        mockMvc.perform(get(EVENT_PUBLIC_URL).param("pageNum", "0"))
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("操作不存在的数据应返回 404")
    @WithMockUser(username = "contentAdmin", roles = "CONTENT_ADMIN")
    void operateMissingDataShouldReturn404() throws Exception {
        mockMvc.perform(put(EVENT_ADMIN_URL + "/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":1958,\"title\":\"不存在\",\"status\":1}"))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(delete(BANNER_ADMIN_URL + "/999999"))
                .andExpect(jsonPath("$.code").value(404));
        mockMvc.perform(get(PHOTO_PUBLIC_URL + "/999999"))
                .andExpect(jsonPath("$.code").value(404));
    }

    /**
     * 发送新增请求并解析返回的主键。
     */
    private long createAndGetId(String url, String body) throws Exception {
        String response = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        return node.get("data").asLong();
    }
}
