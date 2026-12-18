package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 角色新增 / 编辑入参。
 *
 * <p>roleCode 一旦创建不允许修改（编辑时服务端忽略该字段），避免已签发的鉴权规则失效。</p>
 */
@Data
@Schema(description = "角色新增/编辑入参")
public class RoleSaveDTO {

    @Schema(description = "角色编码（大写字母与下划线，创建后不可修改）",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "AUDIT_ADMIN")
    @NotBlank(message = "角色编码不能为空")
    @Size(max = 50, message = "角色编码长度不能超过 50")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,49}$", message = "角色编码只能为大写字母、数字或下划线，且以字母开头")
    private String roleCode;

    @Schema(description = "角色名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "审核管理员")
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称长度不能超过 50")
    private String roleName;

    @Schema(description = "角色描述", example = "负责留言与投稿审核")
    @Size(max = 255, message = "角色描述长度不能超过 255")
    private String description;

    @Schema(description = "排序值，升序", example = "4")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-启用 0-禁用", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status = 1;
}
