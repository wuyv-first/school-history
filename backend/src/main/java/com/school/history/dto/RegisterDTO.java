package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册入参。
 *
 * <p>注册用户默认赋予 USER 角色，角色由服务端固定写入，禁止前端指定。</p>
 */
@Data
@Schema(description = "注册入参")
public class RegisterDTO {

    @Schema(description = "用户名（唯一，字母/数字/下划线，4-20 位）", requiredMode = Schema.RequiredMode.REQUIRED, example = "alumni2024")
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名只能为 4-20 位字母、数字或下划线")
    private String username;

    @Schema(description = "密码（6-32 位）", requiredMode = Schema.RequiredMode.REQUIRED, example = "123456")
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度必须为 6-32 位")
    private String password;

    @Schema(description = "昵称", requiredMode = Schema.RequiredMode.REQUIRED, example = "老校友")
    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过 50")
    private String nickname;

    @Schema(description = "邮箱（选填）", example = "alumni@school.edu.cn")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100")
    private String email;

    @Schema(description = "手机号（选填，11 位）", example = "13800000000")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;
}
