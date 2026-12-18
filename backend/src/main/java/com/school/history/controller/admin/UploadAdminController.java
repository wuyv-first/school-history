package com.school.history.controller.admin;

import com.school.history.common.result.Result;
import com.school.history.service.FileUploadService;
import com.school.history.vo.UploadResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件上传 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问；图片直传对象存储，不落本地磁盘。</p>
 */
@Tag(name = "27-文件上传(后台)", description = "后台文章配图、图库图片的单传 / 多传")
@RestController
@RequestMapping("/api/admin/upload")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class UploadAdminController {

    private final FileUploadService fileUploadService;

    /**
     * 单图上传。
     *
     * @param file 图片文件（jpg/jpeg/png/gif/webp，默认不超过 5MB）
     * @return 访问地址与文件元信息
     */
    @Operation(summary = "后台上传单图", description = "校验图片格式与大小后直传对象存储，返回可公网访问的 URL")
    @PostMapping("/image")
    public Result<UploadResultVO> uploadImage(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        return Result.ok("上传成功", fileUploadService.uploadImage(file));
    }

    /**
     * 多图上传。
     *
     * @param files 图片文件列表（一次最多 9 张）
     * @return 每张图片的访问地址与文件元信息
     */
    @Operation(summary = "后台上传多图", description = "一次最多 9 张，逐张校验格式与大小后直传对象存储")
    @PostMapping("/images")
    public Result<List<UploadResultVO>> uploadImages(
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        return Result.ok("上传成功", fileUploadService.uploadImages(files));
    }
}
