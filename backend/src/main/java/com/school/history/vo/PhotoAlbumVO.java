package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 相册视图对象（列表与详情共用）。
 */
@Data
@Schema(description = "影像相册")
public class PhotoAlbumVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "相册ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "相册名称", example = "历届毕业合影")
    private String name;

    @Schema(description = "相册封面图URL")
    private String coverUrl;

    @Schema(description = "相册描述")
    private String description;

    @Schema(description = "排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1-展示 0-隐藏", example = "1")
    private Integer status;

    @Schema(description = "相册内照片数量", example = "12")
    private Long photoCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
