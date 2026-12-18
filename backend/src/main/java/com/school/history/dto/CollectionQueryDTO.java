package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 我的收藏列表查询参数。
 */
@Data
@Schema(description = "我的收藏列表查询参数")
public class CollectionQueryDTO {

    @Schema(description = "页码，从 1 开始", example = "1", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private Long pageNum = 1L;

    @Schema(description = "每页条数，最大 100", example = "10", defaultValue = "10")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Long pageSize = 10L;

    @Schema(description = "收藏目标类型筛选：ARTICLE-文章 PHOTO-图片 EVENT-时间轴事件，为空表示全部", example = "ARTICLE")
    @Pattern(regexp = "ARTICLE|PHOTO|EVENT", message = "收藏目标类型只能为 ARTICLE、PHOTO、EVENT")
    private String targetType;
}
