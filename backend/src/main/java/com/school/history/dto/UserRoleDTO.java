package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 用户角色分配入参。
 */
@Data
@Schema(description = "用户角色分配入参")
public class UserRoleDTO {

    @Schema(description = "角色ID列表，覆盖式分配（至少一个）", requiredMode = Schema.RequiredMode.REQUIRED, example = "[2]")
    @NotEmpty(message = "至少选择一个角色")
    private List<Long> roleIds;
}
