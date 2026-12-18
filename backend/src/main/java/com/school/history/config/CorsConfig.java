package com.school.history.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * 跨域配置。
 *
 * <p>允许来源通过环境变量 {@code CORS_ORIGINS}（逗号分隔）注入，禁止在前端/后端代码中写死地址。
 * 该 Bean 名为 {@code corsConfigurationSource}，Spring Security 的 {@code http.cors()} 会自动采纳，
 * 从而保证「预检请求不进鉴权」与「跨域头在鉴权失败时依然存在」。</p>
 */
@Configuration
public class CorsConfig {

    /** 允许的前端来源，多个用英文逗号分隔，支持通配写法（如 http://localhost:*） */
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    /** 预检结果缓存秒数 */
    @Value("${app.cors.max-age:3600}")
    private Long maxAge;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.asList(allowedOrigins.split(",")));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(maxAge);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
