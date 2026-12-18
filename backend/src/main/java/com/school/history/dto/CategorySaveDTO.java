package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文章分类新增 / 编辑入参。
 */
@Data
@Schema(description = "分类新增/编辑入参")
public class CategorySaveDTO {

    @Schema(description = "分类名称（唯一）", requiredMode = Schema.RequiredMode.REQUIRED, example = "校史沿革")
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称长度不能超过 50")
    private String name;

    @Schema(description = "分类描述", example = "学校创建、合并、更名等发展历程")
    @Size(max = 255, message = "分类描述长度不能超过 255")
    private String description;

    @Schema(description = "排序值，升序", example = "1")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-启用 0-停用", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status = 1;
}
