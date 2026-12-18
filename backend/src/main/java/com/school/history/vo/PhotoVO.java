package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 照片视图对象（列表与详情共用）。
 */
@Data
@Schema(description = "影像照片")
public class PhotoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "照片ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "所属相册ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long albumId;

    @Schema(description = "所属相册名称", example = "历届毕业合影")
    private String albumName;

    @Schema(description = "图片标题", example = "1985 年秋季运动会")
    private String title;

    @Schema(description = "图片URL")
    private String imageUrl;

    @Schema(description = "图片说明")
    private String description;

    @Schema(description = "拍摄年份", example = "1985")
    private Integer shootYear;

    @Schema(description = "相册内排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1-展示 0-隐藏", example = "1")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
