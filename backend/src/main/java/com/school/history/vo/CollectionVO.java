package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 我的收藏视图对象，附带收藏目标的标题与主图，便于个人中心直接展示。
 */
@Data
@Schema(description = "我的收藏")
public class CollectionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "收藏记录ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "收藏目标类型：ARTICLE-文章 PHOTO-图片 EVENT-时间轴事件", example = "ARTICLE")
    private String targetType;

    @Schema(description = "收藏目标ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long targetId;

    @Schema(description = "收藏目标标题", example = "建校初期：从三间平房到完整校区")
    private String targetTitle;

    @Schema(description = "收藏目标主图URL")
    private String targetImage;

    @Schema(description = "收藏时间")
    private LocalDateTime createTime;
}
