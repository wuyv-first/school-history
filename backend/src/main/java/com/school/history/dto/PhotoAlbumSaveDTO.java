package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 相册新增 / 编辑入参。
 */
@Data
@Schema(description = "相册新增/编辑入参")
public class PhotoAlbumSaveDTO {

    @Schema(description = "相册名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "历届毕业合影")
    @NotBlank(message = "相册名称不能为空")
    @Size(max = 100, message = "相册名称长度不能超过 100")
    private String name;

    @Schema(description = "相册封面图URL", example = "/uploads/demo/album-1.jpg")
    @Size(max = 255, message = "封面图地址长度不能超过 255")
    private String coverUrl;

    @Schema(description = "相册描述")
    @Size(max = 500, message = "相册描述长度不能超过 500")
    private String description;

    @Schema(description = "排序值，升序排列", example = "1")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-展示 0-隐藏", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
