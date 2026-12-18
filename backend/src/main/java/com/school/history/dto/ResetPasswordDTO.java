package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员重置用户密码入参。
 */
@Data
@Schema(description = "重置密码入参")
public class ResetPasswordDTO {

    @Schema(description = "新密码（6-32 位）", requiredMode = Schema.RequiredMode.REQUIRED, example = "123456")
    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度必须为 6-32 位")
    private String newPassword;
}
