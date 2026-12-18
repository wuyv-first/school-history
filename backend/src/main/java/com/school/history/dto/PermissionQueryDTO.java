package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 权限分页查询参数。
 */
@Data
@Schema(description = "权限分页查询参数")
public class PermissionQueryDTO {

    @Schema(description = "页码", example = "1", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private Long pageNum = 1L;

    @Schema(description = "每页条数，最大 100", example = "10", defaultValue = "10")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Long pageSize = 10L;

    @Schema(description = "关键词，匹配权限名称或权限标识", example = "admin:article")
    @Size(max = 100, message = "关键词长度不能超过 100")
    private String keyword;

    @Schema(description = "权限类型：1-目录 2-菜单 3-按钮，为空表示全部", example = "2")
    @Min(value = 1, message = "权限类型只能为 1、2、3")
    @Max(value = 3, message = "权限类型只能为 1、2、3")
    private Integer permType;

    @Schema(description = "状态筛选：1-启用 0-禁用，为空表示全部", example = "1")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
