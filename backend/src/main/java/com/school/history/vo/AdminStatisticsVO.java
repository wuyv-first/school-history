package com.school.history.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 后台数据概览统计视图对象。
 *
 * <p>所有数字均为「未逻辑删除」的数据条数；待审核数指 audit_status = 0 的记录数。</p>
 */
@Data
@Schema(description = "后台数据概览统计")
public class AdminStatisticsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "文章总数", example = "12")
    private Long articleTotal;

    @Schema(description = "已发布文章数", example = "9")
    private Long articlePublished;

    @Schema(description = "栏目（分类）总数", example = "3")
    private Long categoryTotal;

    @Schema(description = "大事记总数", example = "5")
    private Long historyEventTotal;

    @Schema(description = "相册总数", example = "2")
    private Long albumTotal;

    @Schema(description = "照片总数", example = "18")
    private Long photoTotal;

    @Schema(description = "轮播图总数", example = "1")
    private Long bannerTotal;

    @Schema(description = "留言总数", example = "6")
    private Long messageTotal;

    @Schema(description = "待审核留言数", example = "2")
    private Long messagePending;

    @Schema(description = "投稿总数", example = "4")
    private Long contributionTotal;

    @Schema(description = "待审核投稿数", example = "1")
    private Long contributionPending;

    @Schema(description = "用户总数", example = "8")
    private Long userTotal;
}
