package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 投稿列表查询参数（前台、个人中心、后台共用）。
 *
 * <p>auditStatus 仅后台生效：前台固定只查审核通过，个人中心固定按当前登录用户过滤。</p>
 */
@Data
@Schema(description = "投稿列表查询参数")
public class ContributionQueryDTO {

    @Schema(description = "页码，从 1 开始", example = "1", defaultValue = "1")
    @Min(value = 1, message = "页码最小为 1")
    private Long pageNum = 1L;

    @Schema(description = "每页条数，最大 100", example = "10", defaultValue = "10")
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Long pageSize = 10L;

    @Schema(description = "关键词，匹配投稿标题或正文，可为空", example = "图书馆")
    @Size(max = 50, message = "关键词长度不能超过 50")
    private String keyword;

    @Schema(description = "审核状态筛选：0-待审核 1-通过 2-驳回，仅后台生效，为空表示全部", example = "0")
    @Min(value = 0, message = "审核状态只能为 0、1、2")
    @Max(value = 2, message = "审核状态只能为 0、1、2")
    private Integer auditStatus;
}
