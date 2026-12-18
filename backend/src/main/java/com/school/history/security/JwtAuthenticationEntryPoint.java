package com.school.history.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.history.common.result.Result;
import com.school.history.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 未认证处理器：无 token / token 无效或过期访问受保护接口时返回统一 401 结构。
 *
 * <p>保证前端拿到的仍是 { code, message, data }，而不是 Spring Security 默认的 HTML 页面。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        log.warn("未认证访问受保护资源 | uri={} | {}", request.getRequestURI(), authException.getMessage());
        Result<Void> body = Result.fail(ResultCode.UNAUTHORIZED, "未登录或登录状态已过期，请重新登录");
        writeJson(response, body);
    }

    /**
     * 输出 JSON，HTTP 状态与业务码保持一致，便于前端 Axios 拦截器统一处理。
     */
    private void writeJson(HttpServletResponse response, Result<Void> body) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
