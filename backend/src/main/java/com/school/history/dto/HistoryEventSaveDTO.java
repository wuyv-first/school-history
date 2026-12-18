package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 大事记新增 / 编辑入参。
 */
@Data
@Schema(description = "大事记新增/编辑入参")
public class HistoryEventSaveDTO {

    @Schema(description = "事件年份", requiredMode = Schema.RequiredMode.REQUIRED, example = "1958")
    @NotNull(message = "事件年份不能为空")
    @Min(value = 1000, message = "年份最小为 1000")
    @Max(value = 9999, message = "年份最大为 9999")
    private Integer year;

    @Schema(description = "事件月份 1-12，可为空", example = "9")
    @Min(value = 1, message = "月份范围为 1-12")
    @Max(value = 12, message = "月份范围为 1-12")
    private Integer month;

    @Schema(description = "事件标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "学校正式建校")
    @NotBlank(message = "事件标题不能为空")
    @Size(max = 150, message = "事件标题长度不能超过 150")
    private String title;

    @Schema(description = "事件详细描述")
    @Size(max = 5000, message = "事件描述长度不能超过 5000")
    private String description;

    @Schema(description = "事件配图URL", example = "/uploads/demo/history-1.jpg")
    @Size(max = 255, message = "配图地址长度不能超过 255")
    private String imageUrl;

    @Schema(description = "同年份内排序值，升序排列", example = "1")
    @Min(value = 0, message = "排序值不能为负数")
    private Integer sort = 0;

    @Schema(description = "状态：1-展示 0-隐藏", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;
}
