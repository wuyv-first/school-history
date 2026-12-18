package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章列表项视图对象（前台与后台列表共用）。
 *
 * <p>主键与分类ID统一序列化为字符串，规避前端 JS 大整数精度丢失。</p>
 */
@Data
@Schema(description = "文章列表项")
public class ArticleListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "文章ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "标题", example = "建校初期：从三间平房到完整校区")
    private String title;

    @Schema(description = "分类ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    @Schema(description = "分类名称", example = "校史沿革")
    private String categoryName;

    @Schema(description = "封面图URL")
    private String coverUrl;

    @Schema(description = "摘要")
    private String summary;

    @Schema(description = "作者/来源", example = "校史办")
    private String author;

    @Schema(description = "状态：0-草稿 1-已发布", example = "1")
    private Integer status;

    @Schema(description = "浏览次数", example = "128")
    private Integer viewCount;

    @Schema(description = "是否置顶：1-是 0-否", example = "0")
    private Integer isTop;

    @Schema(description = "发布时间")
    private LocalDateTime publishTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
