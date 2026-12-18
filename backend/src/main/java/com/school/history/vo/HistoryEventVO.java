package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 大事记视图对象（列表与详情共用）。
 */
@Data
@Schema(description = "校史大事记")
public class HistoryEventVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "事件ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "事件年份", example = "1958")
    private Integer year;

    @Schema(description = "事件月份，可为空", example = "9")
    private Integer month;

    @Schema(description = "事件标题", example = "学校正式建校")
    private String title;

    @Schema(description = "事件详细描述")
    private String description;

    @Schema(description = "事件配图URL")
    private String imageUrl;

    @Schema(description = "同年份内排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1-展示 0-隐藏", example = "1")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
