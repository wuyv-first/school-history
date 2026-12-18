package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 收藏入参（多态目标：文章 / 图片 / 时间轴事件）。
 */
@Data
@Schema(description = "收藏入参")
public class CollectionAddDTO {

    @Schema(description = "收藏目标类型：ARTICLE-文章 PHOTO-图片 EVENT-时间轴事件",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "ARTICLE")
    @NotBlank(message = "收藏目标类型不能为空")
    @Pattern(regexp = "ARTICLE|PHOTO|EVENT", message = "收藏目标类型只能为 ARTICLE、PHOTO、EVENT")
    private String targetType;

    @Schema(description = "收藏目标ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "收藏目标ID不能为空")
    @Positive(message = "收藏目标ID必须为正整数")
    private Long targetId;
}
