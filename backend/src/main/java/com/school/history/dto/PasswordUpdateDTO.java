package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改本人密码入参。
 *
 * <p>必须提供旧密码，由服务端用 BCrypt 校验通过后才允许更新，防止 token 泄漏后被直接改密。</p>
 */
@Data
@Schema(description = "修改密码入参")
public class PasswordUpdateDTO {

    @Schema(description = "旧密码", requiredMode = Schema.RequiredMode.REQUIRED, example = "123456")
    @NotBlank(message = "旧密码不能为空")
    @Size(min = 6, max = 32, message = "旧密码长度必须为 6-32 位")
    private String oldPassword;

    @Schema(description = "新密码（6-32 位）", requiredMode = Schema.RequiredMode.REQUIRED, example = "654321")
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 32, message = "新密码长度必须为 6-32 位")
    private String newPassword;
}
