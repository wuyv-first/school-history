package com.school.history.controller.publicapi;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.BannerQueryDTO;
import com.school.history.service.BannerService;
import com.school.history.vo.BannerVO;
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
 * 首页轮播图 · 前台公开接口（无需登录）。
 *
 * <p>只暴露展示中的轮播图（status=1），按 sort 升序返回。</p>
 */
@Tag(name = "13-首页轮播(前台)", description = "首页轮播图展示，无需登录")
@RestController
@RequestMapping("/api/public/banners")
@RequiredArgsConstructor
@Validated
public class BannerPublicController {

    private final BannerService bannerService;

    /**
     * 轮播图分页列表。
     *
     * @param query 关键词、分页参数
     * @return 分页结果
     */
    @Operation(summary = "轮播图分页列表", description = "仅返回展示中的轮播图，按排序值升序")
    @GetMapping
    public Result<PageResult<BannerVO>> page(@Valid BannerQueryDTO query) {
        return Result.ok(bannerService.pageForPublic(query));
    }

    /**
     * 轮播图详情。
     *
     * @param id 轮播图ID
     * @return 轮播图详情
     */
    @Operation(summary = "轮播图详情", description = "仅返回展示中的轮播图，其他状态返回 404")
    @GetMapping("/{id}")
    public Result<BannerVO> detail(
            @Parameter(description = "轮播图ID", required = true, example = "1")
            @PathVariable @Positive(message = "轮播图ID必须为正整数") Long id) {
        return Result.ok(bannerService.detailForPublic(id));
    }
}
