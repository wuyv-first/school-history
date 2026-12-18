package com.school.history.controller.publicapi;

import com.school.history.common.result.Result;
import com.school.history.dto.LoginDTO;
import com.school.history.dto.RegisterDTO;
import com.school.history.service.AuthService;
import com.school.history.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证 · 公开接口（无需登录）。
 *
 * <p>登录与注册是唯一不做鉴权的写接口，已在 SecurityConfig 的 /api/public/** 白名单中放行。</p>
 */
@Tag(name = "01-认证(前台)", description = "登录与注册，无需登录即可访问")
@RestController
@RequestMapping("/api/public/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 登录。
     *
     * @param dto 用户名与密码
     * @return token、有效期与用户信息（含角色、权限码）
     */
    @Operation(summary = "登录", description = "BCrypt 校验密码，成功后签发 JWT；用户名不存在与密码错误统一提示")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok("登录成功", authService.login(dto));
    }

    /**
     * 注册。
     *
     * @param dto 注册信息
     * @return 新用户ID
     */
    @Operation(summary = "注册", description = "注册用户默认赋予普通用户（USER）角色，密码以 BCrypt 存储")
    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok("注册成功", authService.register(dto));
    }
}
