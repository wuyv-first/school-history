package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 个人资料修改入参（仅能修改自己的资料，归属由服务端从 token 解析，不接受前端传 userId）。
 */
@Data
@Schema(description = "个人资料修改入参")
public class ProfileUpdateDTO {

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

    @Schema(description = "头像URL", example = "/uploads/avatar/1.png")
    @Size(max = 255, message = "头像地址长度不能超过 255")
    private String avatar;
}
