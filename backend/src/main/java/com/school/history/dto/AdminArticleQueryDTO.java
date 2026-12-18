package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台文章列表查询参数。
 *
 * <p>与前台查询的差异：可额外按发布状态筛选（草稿 / 已发布 / 全部）。</p>
 */
@Data
@Schema(description = "后台文章列表查询参数")
public class AdminArticleQueryDTO {

    @Schema(description = "页码，从 1 开始", example = "1", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private Long pageNum = 1L;

    @Schema(description = "每页条数，最大 100", example = "10", defaultValue = "10")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Long pageSize = 10L;

    @Schema(description = "关键词，匹配标题或摘要，可为空", example = "校史")
    @Size(max = 50, message = "关键词长度不能超过 50")
    private String keyword;

    @Schema(description = "分类ID，可为空表示全部", example = "1")
    private Long categoryId;

    @Schema(description = "状态筛选：0-草稿 1-已发布，为空表示全部", example = "1")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
