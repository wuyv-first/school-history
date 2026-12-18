package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 校史投稿提交入参。
 *
 * <p>投稿人取 token 解析的当前用户，前端传入的 userId 一律忽略。</p>
 */
@Data
@Schema(description = "校史投稿提交入参")
public class ContributionSubmitDTO {

    @Schema(description = "投稿标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "回忆八十年代的图书馆")
    @NotBlank(message = "投稿标题不能为空")
    @Size(max = 150, message = "投稿标题长度不能超过 150")
    private String title;

    @Schema(description = "投稿正文", requiredMode = Schema.RequiredMode.REQUIRED,
            example = "1985 年，图书馆从两间平房搬进了新馆……")
    @NotBlank(message = "投稿正文不能为空")
    @Size(max = 20000, message = "投稿正文长度不能超过 20000 字")
    private String content;

    @Schema(description = "联系方式（便于核实，可选）", example = "138****0000")
    @Size(max = 100, message = "联系方式长度不能超过 100")
    private String contact;

    @Schema(description = "附件/图片URL（可选）", example = "/uploads/demo/contrib-1.jpg")
    @Size(max = 255, message = "附件地址长度不能超过 255")
    private String attachUrl;
}
