package com.school.history.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件上传结果。
 */
@Data
@Schema(description = "文件上传结果")
public class UploadResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "文件访问地址（对象存储外链）", example = "https://cdn.example.com/upload/2026/12/15/xxx.png")
    private String url;

    @Schema(description = "对象键（存储桶内路径）", example = "upload/2026/12/15/xxx.png")
    private String objectKey;

    @Schema(description = "原始文件名", example = "校史馆门头.png")
    private String originalName;

    @Schema(description = "文件大小（字节）", example = "204800")
    private Long size;

    @Schema(description = "文件内容类型", example = "image/png")
    private String contentType;
}
