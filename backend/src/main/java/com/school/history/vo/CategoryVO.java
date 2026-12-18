package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 文章分类视图对象。
 */
@Data
@Schema(description = "文章分类")
public class CategoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "分类ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "分类名称", example = "校史沿革")
    private String name;

    @Schema(description = "分类描述")
    private String description;

    @Schema(description = "排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1-启用 0-停用", example = "1")
    private Integer status;

    @Schema(description = "该分类下文章数（仅后台列表返回）", example = "3")
    private Long articleCount;
}
