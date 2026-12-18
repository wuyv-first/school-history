package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.PhotoAlbumQueryDTO;
import com.school.history.service.PhotoAlbumService;
import com.school.history.vo.PhotoAlbumVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 影像相册 · 前台公开接口（无需登录）。
 *
 * <p>只暴露展示中的相册（status=1），照片数只统计展示中的照片。</p>
 */
@Tag(name = "12-影像图库(前台)", description = "相册与照片浏览，无需登录")
@RestController
@RequestMapping("/api/public/albums")
@RequiredArgsConstructor
@Validated
public class PhotoAlbumPublicController {

    private final PhotoAlbumService photoAlbumService;

    /**
     * 相册分页列表。
     *
     * @param query 关键词、分页参数
     * @return 分页结果
     */
    @Operation(summary = "相册分页列表", description = "仅返回展示中的相册，支持名称/描述关键词筛选")
    @GetMapping
    public Result<PageResult<PhotoAlbumVO>> page(@Valid PhotoAlbumQueryDTO query) {
        return Result.ok(photoAlbumService.pageForPublic(query));
    }

    /**
     * 相册详情。
     *
     * @param id 相册ID
     * @return 相册详情
     */
    @Operation(summary = "相册详情", description = "仅返回展示中的相册，其他状态返回 404")
    @GetMapping("/{id}")
    public Result<PhotoAlbumVO> detail(
            @Parameter(description = "相册ID", required = true, example = "1")
            @PathVariable @Positive(message = "相册ID必须为正整数") Long id) {
        return Result.ok(photoAlbumService.detailForPublic(id));
    }
}
