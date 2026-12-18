package com.school.history.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 登录成功返回体。
 */
@Data
@Schema(description = "登录成功返回")
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "JWT 令牌，后续请求放入 Authorization 头", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String token;

    @Schema(description = "令牌类型，固定为 Bearer", example = "Bearer")
    private String tokenType;

    @Schema(description = "有效期（秒）", example = "86400")
    private Long expiresIn;

    @Schema(description = "登录用户信息（含角色与权限码）")
    private UserInfoVO userInfo;
}
