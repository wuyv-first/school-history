package com.school.history.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 文章详情视图对象：在列表字段基础上补充正文与更新时间。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "文章详情")
public class ArticleDetailVO extends ArticleListVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "正文（纯文本）")
    private String content;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
