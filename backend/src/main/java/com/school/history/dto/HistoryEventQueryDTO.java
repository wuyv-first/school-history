package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 大事记列表查询参数（前台与后台共用）。
 *
 * <p>status 仅后台生效，前台服务层固定只查询展示中的数据。</p>
 */
@Data
@Schema(description = "大事记列表查询参数")
public class HistoryEventQueryDTO {

    @Schema(description = "页码，从 1 开始", example = "1", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private Long pageNum = 1L;

    @Schema(description = "每页条数，最大 100", example = "10", defaultValue = "10")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Long pageSize = 10L;

    @Schema(description = "关键词，匹配标题或描述，可为空", example = "复校")
    @Size(max = 50, message = "关键词长度不能超过 50")
    private String keyword;

    @Schema(description = "事件年份，可为空表示全部", example = "1958")
    @Min(value = 1000, message = "年份最小为 1000")
    @Max(value = 9999, message = "年份最大为 9999")
    private Integer year;

    @Schema(description = "状态筛选：1-展示 0-隐藏，仅后台生效，为空表示全部", example = "1")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
