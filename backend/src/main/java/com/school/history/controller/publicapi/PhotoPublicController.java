package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.PhotoQueryDTO;
import com.school.history.service.PhotoService;
import com.school.history.vo.PhotoVO;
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
 * 影像照片 · 前台公开接口（无需登录）。
 *
 * <p>只暴露展示中相册内的展示中照片；相册被隐藏时其照片同步对前台不可见。</p>
 */
@Tag(name = "12-影像图库(前台)", description = "相册与照片浏览，无需登录")
@RestController
@RequestMapping("/api/public/photos")
@RequiredArgsConstructor
@Validated
public class PhotoPublicController {

    private final PhotoService photoService;

    /**
     * 照片分页列表。
     *
     * @param query 关键词、相册ID、分页参数
     * @return 分页结果
     */
    @Operation(summary = "照片分页列表", description = "仅返回展示中相册内的展示中照片，支持关键词与相册筛选")
    @GetMapping
    public Result<PageResult<PhotoVO>> page(@Valid PhotoQueryDTO query) {
        return Result.ok(photoService.pageForPublic(query));
    }

    /**
     * 照片详情。
     *
     * @param id 照片ID
     * @return 照片详情
     */
    @Operation(summary = "照片详情", description = "照片或其所属相册未展示时返回 404")
    @GetMapping("/{id}")
    public Result<PhotoVO> detail(
            @Parameter(description = "照片ID", required = true, example = "1")
            @PathVariable @Positive(message = "照片ID必须为正整数") Long id) {
        return Result.ok(photoService.detailForPublic(id));
    }
}
