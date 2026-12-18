package com.school.history.controller;

import com.school.history.service.FileStorageService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * 文件上传模块接口回归测试。
 *
 * <p>测试用 {@link FileStorageService} 的假实现替代真实对象存储，避免依赖外网与密钥；
 * 覆盖：权限校验、单图/多图上传成功返回 URL、格式白名单、空文件、超大小、超数量。
 * 真实密钥配置后由七牛/COS 实现接管，无需改动业务代码。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FileUploadApiTest {

    /** 假存储：直接拼装固定 CDN 前缀，验证业务链路不依赖外部服务 */
    @TestConfiguration
    static class FakeStorageConfig {

        @Bean
        @Primary
        FileStorageService fakeFileStorageService() {
            return (file, objectKey) -> "https://fake.cdn.example.com/" + objectKey;
        }
    }

    @Autowired
    private MockMvc mockMvc;

    private static final String USER_IMAGE_URL = "/api/user/upload/image";

    private static final String USER_IMAGES_URL = "/api/user/upload/images";

    private static final String ADMIN_IMAGE_URL = "/api/admin/upload/image";

    /** 1x1 PNG 最小字节，仅用于占位 */
    private static final byte[] PNG_BYTES = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
    };

    @Test
    @DisplayName("匿名上传应返回 401")
    void anonymousShouldBeUnauthorized() throws Exception {
        mockMvc.perform(multipart(USER_IMAGE_URL)
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG_BYTES)))
                .andExpect(jsonPath("$.code").value(401));
        mockMvc.perform(multipart(ADMIN_IMAGE_URL)
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG_BYTES)))
                .andExpect(jsonPath("$.code").value(401));
    }

    @Test
    @DisplayName("普通用户上传单图成功，返回对象存储 URL 与文件元信息")
    @WithMockUser(username = "alumni", roles = "USER")
    void userUploadSingleImage() throws Exception {
        mockMvc.perform(multipart(USER_IMAGE_URL)
                        .file(new MockMultipartFile("file", "校史馆门头.png", "image/png", PNG_BYTES)))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.url")
                        .value(org.hamcrest.Matchers.startsWith("https://fake.cdn.example.com/upload/")))
                .andExpect(jsonPath("$.data.objectKey")
                        .value(org.hamcrest.Matchers.endsWith(".png")))
                .andExpect(jsonPath("$.data.originalName").value("校史馆门头.png"))
                .andExpect(jsonPath("$.data.size").value(PNG_BYTES.length))
                .andExpect(jsonPath("$.data.contentType").value("image/png"));
    }

    @Test
    @DisplayName("多图上传成功，返回多条地址")
    @WithMockUser(username = "alumni", roles = "USER")
    void userUploadMultipleImages() throws Exception {
        mockMvc.perform(multipart(USER_IMAGES_URL)
                        .file(new MockMultipartFile("files", "a.jpg", "image/jpeg", PNG_BYTES))
                        .file(new MockMultipartFile("files", "b.webp", "image/webp", PNG_BYTES)))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].url")
                        .value(org.hamcrest.Matchers.startsWith("https://fake.cdn.example.com/")));
    }

    @Test
    @DisplayName("多图超过 9 张应返回参数错误")
    @WithMockUser(username = "alumni", roles = "USER")
    void tooManyImagesShouldFail() throws Exception {
        var request = multipart(USER_IMAGES_URL);
        for (int i = 0; i < 10; i++) {
            request.file(new MockMultipartFile("files", "p" + i + ".png", "image/png", PNG_BYTES));
        }
        mockMvc.perform(request)
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("最多上传")));
    }

    @Test
    @DisplayName("空文件、非图片、非法扩展名、超大小均应返回参数错误")
    @WithMockUser(username = "alumni", roles = "USER")
    void invalidFileShouldReturn400() throws Exception {
        // 空文件
        mockMvc.perform(multipart(USER_IMAGE_URL)
                        .file(new MockMultipartFile("file", "empty.png", "image/png", new byte[0])))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不能为空")));
        // 非图片内容类型
        mockMvc.perform(multipart(USER_IMAGE_URL)
                        .file(new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes())))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("只能上传图片")));
        // 图片类型但扩展名不在白名单
        mockMvc.perform(multipart(USER_IMAGE_URL)
                        .file(new MockMultipartFile("file", "evil.exe", "image/png", PNG_BYTES)))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("格式不支持")));
        // 超过 5MB
        byte[] oversize = new byte[6 * 1024 * 1024];
        mockMvc.perform(multipart(USER_IMAGE_URL)
                        .file(new MockMultipartFile("file", "big.png", "image/png", oversize)))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("不能超过")));
        // 未携带文件
        mockMvc.perform(multipart(USER_IMAGE_URL))
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    @DisplayName("普通用户访问后台上传接口返回 403，内容管理员可正常上传")
    void adminUploadRequiresAdminRole() throws Exception {
        mockMvc.perform(multipart(ADMIN_IMAGE_URL)
                        .file(new MockMultipartFile("file", "a.png", "image/png", PNG_BYTES))
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("guest").roles("USER")))
                .andExpect(jsonPath("$.code").value(403));
        mockMvc.perform(multipart(ADMIN_IMAGE_URL)
                        .file(new MockMultipartFile("file", "b.png", "image/png", PNG_BYTES))
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("contentAdmin").roles("CONTENT_ADMIN")))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.url")
                        .value(org.hamcrest.Matchers.startsWith("https://fake.cdn.example.com/upload/")));
    }
}
