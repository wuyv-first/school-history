package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 内容状态切换入参（大事记 / 相册 / 照片 / 轮播图共用）。
 *
 * <p>状态含义统一为：1-展示（前台可见）、0-隐藏（仅后台可见）。</p>
 */
@Data
@Schema(description = "内容状态切换入参")
public class StatusDTO {

    @Schema(description = "目标状态：1-展示 0-隐藏", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
