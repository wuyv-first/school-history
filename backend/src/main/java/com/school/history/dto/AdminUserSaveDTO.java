package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 后台新增 / 编辑用户入参。
 *
 * <p>新增时必须提供 username 与 password；编辑时 username 与 password 均忽略（改密走单独接口），
 * 由服务端根据场景决定实际使用哪些字段。</p>
 */
@Data
@Schema(description = "后台用户新增/编辑入参")
public class AdminUserSaveDTO {

    @Schema(description = "用户名，仅新增时使用（4-20 位字母/数字/下划线）", example = "content01")
    @Pattern(regexp = "^$|^[A-Za-z0-9_]{4,20}$", message = "用户名只能为 4-20 位字母、数字或下划线")
    private String username;

    @Schema(description = "初始密码，仅新增时使用（6-32 位）", example = "123456")
    @Size(max = 32, message = "密码长度不能超过 32")
    private String password;

    @Schema(description = "昵称", requiredMode = Schema.RequiredMode.REQUIRED, example = "内容管理员")
    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过 50")
    private String nickname;

    @Schema(description = "邮箱（选填）", example = "content@school.edu.cn")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过 100")
    private String email;

    @Schema(description = "手机号（选填，11 位）", example = "13800000000")
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "头像URL")
    @Size(max = 255, message = "头像地址长度不能超过 255")
    private String avatar;

    @Schema(description = "状态：1-正常 0-禁用", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;

    @Schema(description = "角色ID列表（至少一个）", requiredMode = Schema.RequiredMode.REQUIRED, example = "[3]")
    @NotEmpty(message = "至少选择一个角色")
    private List<Long> roleIds;
}
