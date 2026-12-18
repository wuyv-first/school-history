package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.BannerQueryDTO;
import com.school.history.dto.BannerSaveDTO;
import com.school.history.dto.StatusDTO;
import com.school.history.service.BannerService;
import com.school.history.vo.BannerVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页轮播图 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "26-轮播图管理(后台)", description = "轮播图新增、编辑、逻辑删除、分页查询与状态切换")
@RestController
@RequestMapping("/api/admin/banners")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class BannerAdminController {

    private final BannerService bannerService;

    /**
     * 后台轮播图分页列表。
     *
     * @param query 关键词、状态、分页参数
     * @return 分页结果（含隐藏数据）
     */
    @Operation(summary = "轮播图分页列表", description = "可按状态筛选，返回全部未删除轮播图，按排序值升序")
    @GetMapping
    public Result<PageResult<BannerVO>> page(@Valid BannerQueryDTO query) {
        return Result.ok(bannerService.pageForAdmin(query));
    }

    /**
     * 新增轮播图。
     *
     * @param dto 轮播图内容
     * @return 新轮播图ID
     */
    @Operation(summary = "新增轮播图", description = "标题、图片地址、状态必填")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody BannerSaveDTO dto) {
        return Result.ok("新增成功", bannerService.create(dto));
    }

    /**
     * 编辑轮播图。
     *
     * @param id  轮播图ID
     * @param dto 轮播图内容
     * @return 操作结果
     */
    @Operation(summary = "编辑轮播图", description = "按ID全量更新，轮播图不存在时返回 404")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "轮播图ID", required = true, example = "1")
            @PathVariable @Positive(message = "轮播图ID必须为正整数") Long id,
            @Valid @RequestBody BannerSaveDTO dto) {
        bannerService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除轮播图。
     *
     * @param id 轮播图ID
     * @return 操作结果
     */
    @Operation(summary = "删除轮播图", description = "逻辑删除（is_deleted 置 1），数据不做物理清除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "轮播图ID", required = true, example = "1")
            @PathVariable @Positive(message = "轮播图ID必须为正整数") Long id) {
        bannerService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     *
     * @param id  轮播图ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "轮播图状态切换", description = "在展示(1)与隐藏(0)之间切换，隐藏后前台不可见")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "轮播图ID", required = true, example = "1")
            @PathVariable @Positive(message = "轮播图ID必须为正整数") Long id,
            @Valid @RequestBody StatusDTO dto) {
        bannerService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }
}
