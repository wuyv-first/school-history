package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 留言审核入参。
 *
 * <p>审核结果只允许 1-通过 / 2-驳回；驳回时建议填写备注说明原因。</p>
 */
@Data
@Schema(description = "留言审核入参")
public class MessageAuditDTO {

    @Schema(description = "审核结果：1-通过 2-驳回", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "审核结果不能为空")
    @Min(value = 1, message = "审核结果只能为 1（通过）或 2（驳回）")
    @Max(value = 2, message = "审核结果只能为 1（通过）或 2（驳回）")
    private Integer auditStatus;

    @Schema(description = "审核备注（驳回时填写原因）", example = "内容与校史无关")
    @Size(max = 255, message = "审核备注长度不能超过 255")
    private String auditRemark;
}
