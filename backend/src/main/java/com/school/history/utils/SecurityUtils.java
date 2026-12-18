package com.school.history.utils;

import com.school.history.security.LoginUser;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 安全上下文工具类。
 *
 * <p>用于读取当前登录用户信息（操作人填充、本人数据归属校验）。鉴权模块尚未接入或匿名访问时，
 * 相关方法返回 null / {@link #ANONYMOUS}，保证业务代码不会因空指针中断。</p>
 */
public final class SecurityUtils {

    /** 未登录时的占位用户名 */
    public static final String ANONYMOUS = "anonymous";

    private SecurityUtils() {
    }

    /**
     * 获取当前登录用户主体。
     *
     * @return 登录用户；未登录或匿名访问时返回 null
     */
    public static LoginUser getCurrentLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authentication.getPrincipal() instanceof LoginUser loginUser ? loginUser : null;
    }

    /**
     * 获取当前登录用户ID。
     *
     * @return 用户ID；未登录时返回 null
     */
    public static Long getCurrentUserId() {
        LoginUser loginUser = getCurrentLoginUser();
        return loginUser == null ? null : loginUser.getUserId();
    }

    /**
     * 获取当前登录用户名。
     *
     * @return 用户名；未登录或匿名访问时返回 "anonymous"
     */
    public static String getCurrentUsername() {
        LoginUser loginUser = getCurrentLoginUser();
        if (loginUser != null && loginUser.getUsername() != null && !loginUser.getUsername().isBlank()) {
            return loginUser.getUsername();
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return ANONYMOUS;
        }
        String username = authentication.getName();
        return (username == null || username.isBlank()) ? ANONYMOUS : username;
    }
}
