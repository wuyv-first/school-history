package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 留言提交入参。
 *
 * <p>提交人取 token 解析的当前用户，前端传入的 userId 一律忽略，避免冒名留言。</p>
 */
@Data
@Schema(description = "校友留言提交入参")
public class MessageSubmitDTO {

    @Schema(description = "留言内容", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "祝母校越来越好，愿校史馆越办越精彩。")
    @NotBlank(message = "留言内容不能为空")
    @Size(max = 1000, message = "留言内容长度不能超过 1000")
    private String content;
}
