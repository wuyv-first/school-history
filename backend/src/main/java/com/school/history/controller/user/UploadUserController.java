package com.school.history.controller.user;

import com.school.history.common.result.Result;
import com.school.history.service.FileUploadService;
import com.school.history.vo.UploadResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件上传 · 登录用户接口（/api/user/**，任意已登录角色可访问）。
 *
 * <p>用于投稿附件与个人头像：图片直传对象存储，服务端不落本地磁盘，仅返回访问地址。</p>
 */
@Tag(name = "04-文件上传(需登录)", description = "图片单传 / 多传，返回对象存储访问地址")
@RestController
@RequestMapping("/api/user/upload")
@RequiredArgsConstructor
public class UploadUserController {

    private final FileUploadService fileUploadService;

    /**
     * 单图上传。
     *
     * @param file 图片文件（jpg/jpeg/png/gif/webp，默认不超过 5MB）
     * @return 访问地址与文件元信息
     */
    @Operation(summary = "单图上传", description = "校验图片格式与大小后直传对象存储，返回可公网访问的 URL")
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
    @Operation(summary = "多图上传", description = "一次最多 9 张，逐张校验格式与大小后直传对象存储")
    @PostMapping("/images")
    public Result<List<UploadResultVO>> uploadImages(
            @RequestParam(value = "files", required = false) List<MultipartFile> files) {
        return Result.ok("上传成功", fileUploadService.uploadImages(files));
    }
}
