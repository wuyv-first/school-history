package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 角色权限分配入参（覆盖式）。
 */
@Data
@Schema(description = "角色权限分配入参")
public class RolePermissionDTO {

    @Schema(description = "权限ID列表，覆盖式分配（至少一个）", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "[1, 2, 3]")
    @NotEmpty(message = "至少选择一个权限")
    private List<Long> permissionIds;
}
