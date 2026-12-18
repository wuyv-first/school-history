package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 轮播图视图对象（列表与详情共用）。
 */
@Data
@Schema(description = "首页轮播图")
public class BannerVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "轮播图ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "轮播标题", example = "建校 65 周年校庆")
    private String title;

    @Schema(description = "轮播图片URL")
    private String imageUrl;

    @Schema(description = "跳转链接，可为前端路由", example = "/articles/1")
    private String linkUrl;

    @Schema(description = "排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1-展示 0-隐藏", example = "1")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
