package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 校史投稿视图对象（前台公开列表、个人中心、后台审核共用）。
 *
 * <p>联系方式属于个人隐私：前台公开列表与详情不返回，仅本人与后台可见。</p>
 */
@Data
@Schema(description = "校史投稿")
public class ContributionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "投稿ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "投稿用户ID", example = "2")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    @Schema(description = "投稿用户昵称", example = "1978 届校友")
    private String nickname;

    @Schema(description = "投稿标题", example = "回忆八十年代的图书馆")
    private String title;

    @Schema(description = "投稿正文")
    private String content;

    @Schema(description = "联系方式（仅本人与后台可见）", example = "138****0000")
    private String contact;

    @Schema(description = "附件/图片URL")
    private String attachUrl;

    @Schema(description = "审核状态：0-待审核 1-通过 2-驳回", example = "1")
    private Integer auditStatus;

    @Schema(description = "审核备注（驳回原因）", example = "内容与校史无关")
    private String auditRemark;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "转成的文章ID（未转文章时为空）", example = "12")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long articleId;

    @Schema(description = "提交时间")
    private LocalDateTime createTime;
}
