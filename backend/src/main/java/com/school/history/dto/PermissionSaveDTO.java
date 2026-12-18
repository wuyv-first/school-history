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
 * 权限新增 / 编辑入参。
 */
@Data
@Schema(description = "权限新增/编辑入参")
public class PermissionSaveDTO {

    @Schema(description = "父级权限ID，0 表示顶级", example = "2")
    @Min(value = 0, message = "父级ID不能为负数")
    private Long parentId = 0L;

    @Schema(description = "权限名称（菜单名称）", requiredMode = Schema.RequiredMode.REQUIRED, example = "文章管理")
    @NotBlank(message = "权限名称不能为空")
    @Size(max = 50, message = "权限名称长度不能超过 50")
    private String permName;

    @Schema(description = "权限标识，全局唯一", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "admin:article:list")
    @NotBlank(message = "权限标识不能为空")
    @Size(max = 100, message = "权限标识长度不能超过 100")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9:_-]{1,99}$", message = "权限标识只能为字母、数字、冒号、下划线或中划线")
    private String permCode;

    @Schema(description = "权限类型：1-目录 2-菜单 3-按钮", requiredMode = Schema.RequiredMode.REQUIRED, example = "2")
    @NotNull(message = "权限类型不能为空")
    @Min(value = 1, message = "权限类型只能为 1、2、3")
    @Max(value = 3, message = "权限类型只能为 1、2、3")
    private Integer permType;

    @Schema(description = "前端路由路径（目录/菜单必填语义，按钮可空）", example = "/admin/content/article")
    @Size(max = 200, message = "路由路径长度不能超过 200")
    private String path;

    @Schema(description = "前端组件路径", example = "admin/content/ArticleList")
    @Size(max = 200, message = "组件路径长度不能超过 200")
    private String component;

    @Schema(description = "菜单图标", example = "Tickets")
    @Size(max = 100, message = "图标长度不能超过 100")
    private String icon;

    @Schema(description = "同级排序值，升序", example = "1")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-启用 0-禁用", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status = 1;
}
