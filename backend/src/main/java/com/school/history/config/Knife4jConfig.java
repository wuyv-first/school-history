package com.school.history.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j（OpenAPI 3）接口文档配置。
 *
 * <p>访问地址：{@code http://localhost:8080/doc.html}
 * （原始 OpenAPI JSON：{@code /v3/api-docs}）</p>
 *
 * <p>按接口前缀三级划分拆分为三个分组，与权限体系一一对应：
 * public 免登录、user 登录用户、admin 管理角色。</p>
 */
@Configuration
public class Knife4jConfig {

    /** JWT 安全方案名称，供文档页面的 Authorize 按钮使用 */
    private static final String SECURITY_SCHEME_NAME = "Authorization";

    @Bean
    public OpenAPI schoolHistoryOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("校史 Web 网站 · 接口文档")
                        .description("课程设计 MVP 版本：校史展示 / 内容管理 / 用户互动。"
                                + "接口按 /api/public、/api/user、/api/admin 三级前缀划分。")
                        .version("v1.0.0")
                        .contact(new Contact().name("校史项目组")))
                // 声明 Bearer JWT，后续鉴权模块完成后可在文档页面直接填 token 调试
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }

    /** 公开接口分组：无需登录 */
    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("01-公开接口(public)")
                .pathsToMatch("/api/public/**")
                .build();
    }

    /** 登录用户接口分组 */
    @Bean
    public GroupedOpenApi userApi() {
        return GroupedOpenApi.builder()
                .group("02-用户接口(user)")
                .pathsToMatch("/api/user/**")
                .build();
    }

    /** 管理端接口分组 */
    @Bean
    public GroupedOpenApi adminApi() {
        return GroupedOpenApi.builder()
                .group("03-管理接口(admin)")
                .pathsToMatch("/api/admin/**")
                .build();
    }
}
