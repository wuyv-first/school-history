package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 照片新增 / 编辑入参。
 */
@Data
@Schema(description = "照片新增/编辑入参")
public class PhotoSaveDTO {

    @Schema(description = "所属相册ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "所属相册不能为空")
    private Long albumId;

    @Schema(description = "图片标题", example = "1985 年秋季运动会")
    @Size(max = 150, message = "图片标题长度不能超过 150")
    private String title;

    @Schema(description = "图片URL", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "/uploads/demo/photo-1.jpg")
    @NotBlank(message = "图片地址不能为空")
    @Size(max = 255, message = "图片地址长度不能超过 255")
    private String imageUrl;

    @Schema(description = "图片说明")
    @Size(max = 500, message = "图片说明长度不能超过 500")
    private String description;

    @Schema(description = "拍摄年份", example = "1985")
    @Min(value = 1000, message = "拍摄年份最小为 1000")
    @Max(value = 9999, message = "拍摄年份最大为 9999")
    private Integer shootYear;

    @Schema(description = "相册内排序值，升序排列", example = "1")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-展示 0-隐藏", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
