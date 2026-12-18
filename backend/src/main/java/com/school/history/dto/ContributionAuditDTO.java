package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 投稿审核入参。
 *
 * <p>审核通过时可选地将投稿转为文章草稿：此时必须指定分类，生成的文章状态为草稿，需再经文章发布流程上架。</p>
 */
@Data
@Schema(description = "投稿审核入参")
public class ContributionAuditDTO {

    @Schema(description = "审核结果：1-通过 2-驳回", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "审核结果不能为空")
    @Min(value = 1, message = "审核结果只能为 1（通过）或 2（驳回）")
    @Max(value = 2, message = "审核结果只能为 1（通过）或 2（驳回）")
    private Integer auditStatus;

    @Schema(description = "审核备注（驳回时填写原因）", example = "内容与校史无关")
    @Size(max = 255, message = "审核备注长度不能超过 255")
    private String auditRemark;

    @Schema(description = "审核通过时是否转为文章草稿，默认 false", example = "false")
    private Boolean createArticle = Boolean.FALSE;

    @Schema(description = "转为文章草稿时使用的分类ID（createArticle=true 时必填）", example = "1")
    private Long categoryId;
}
