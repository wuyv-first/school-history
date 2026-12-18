package com.school.history.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文章新增 / 编辑入参。
 *
 * <p>新增与编辑复用同一结构：新增忽略主键，编辑时主键取自路径参数 {@code /api/admin/articles/{id}}。</p>
 */
@Data
@Schema(description = "文章新增/编辑入参")
public class ArticleSaveDTO {

    @Schema(description = "标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "建校初期：从三间平房到完整校区")
    @NotBlank(message = "标题不能为空")
    @Size(max = 150, message = "标题长度不能超过 150")
    private String title;

    @Schema(description = "分类ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "分类不能为空")
    private Long categoryId;

    @Schema(description = "封面图URL", example = "/uploads/demo/cover-1.jpg")
    @Size(max = 255, message = "封面图地址长度不能超过 255")
    private String coverUrl;

    @Schema(description = "摘要，用于列表展示", example = "1958 年秋，学校在城郊三间平房中开学。")
    @Size(max = 500, message = "摘要长度不能超过 500")
    private String summary;

    @Schema(description = "正文（纯文本）", requiredMode = Schema.RequiredMode.REQUIRED, example = "1958 年秋，学校在城郊三间平房中开学……")
    @NotBlank(message = "正文不能为空")
    @Size(max = 20000, message = "正文长度不能超过 20000 字")
    private String content;

    @Schema(description = "作者/来源，为空时自动填充当前操作人", example = "校史办")
    @Size(max = 50, message = "作者长度不能超过 50")
    private String author;

    @Schema(description = "状态：0-草稿 1-已发布", requiredMode = Schema.RequiredMode.REQUIRED, example = "0")
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为 0 或 1")
    @Max(value = 1, message = "状态值只能为 0 或 1")
    private Integer status;

    @Schema(description = "是否置顶：1-是 0-否，默认 0", example = "0")
    @Min(value = 0, message = "置顶标记只能为 0 或 1")
    @Max(value = 1, message = "置顶标记只能为 0 或 1")
    private Integer isTop = 0;
}
