package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 前台文章列表查询参数。
 *
 * <p>分页参数统一 pageNum / pageSize；前台不提供状态筛选，服务层强制只查询已发布文章。</p>
 */
@Data
@Schema(description = "前台文章列表查询参数")
public class ArticleQueryDTO {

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
}
