package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 轮播图新增 / 编辑入参。
 */
@Data
@Schema(description = "轮播图新增/编辑入参")
public class BannerSaveDTO {

    @Schema(description = "轮播标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "建校 65 周年校庆")
    @NotBlank(message = "轮播标题不能为空")
    @Size(max = 100, message = "轮播标题长度不能超过 100")
    private String title;

    @Schema(description = "轮播图片URL", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "/uploads/demo/banner-1.jpg")
    @NotBlank(message = "轮播图片地址不能为空")
    @Size(max = 255, message = "轮播图片地址长度不能超过 255")
    private String imageUrl;

    @Schema(description = "跳转链接，可为前端路由", example = "/articles/1")
    @Size(max = 255, message = "跳转链接长度不能超过 255")
    private String linkUrl;

    @Schema(description = "排序值，升序排列", example = "1")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-展示 0-隐藏", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
