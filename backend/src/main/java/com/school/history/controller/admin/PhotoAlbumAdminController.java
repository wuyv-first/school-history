package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.PhotoAlbumQueryDTO;
import com.school.history.dto.PhotoAlbumSaveDTO;
import com.school.history.dto.StatusDTO;
import com.school.history.service.PhotoAlbumService;
import com.school.history.vo.PhotoAlbumVO;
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
 * 影像相册 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "25-影像图库管理(后台)", description = "相册与照片的增删改查、状态切换")
@RestController
@RequestMapping("/api/admin/albums")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class PhotoAlbumAdminController {

    private final PhotoAlbumService photoAlbumService;

    /**
     * 后台相册分页列表。
     *
     * @param query 关键词、状态、分页参数
     * @return 分页结果（含隐藏数据）
     */
    @Operation(summary = "相册分页列表", description = "可按状态筛选，返回全部未删除相册并统计照片数")
    @GetMapping
    public Result<PageResult<PhotoAlbumVO>> page(@Valid PhotoAlbumQueryDTO query) {
        return Result.ok(photoAlbumService.pageForAdmin(query));
    }

    /**
     * 新增相册。
     *
     * @param dto 相册内容
     * @return 新相册ID
     */
    @Operation(summary = "新增相册", description = "相册名称唯一，重名时返回业务错误")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody PhotoAlbumSaveDTO dto) {
        return Result.ok("新增成功", photoAlbumService.create(dto));
    }

    /**
     * 编辑相册。
     *
     * @param id  相册ID
     * @param dto 相册内容
     * @return 操作结果
     */
    @Operation(summary = "编辑相册", description = "按ID更新相册，名称与其他相册重名时拒绝")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "相册ID", required = true, example = "1")
            @PathVariable @Positive(message = "相册ID必须为正整数") Long id,
            @Valid @RequestBody PhotoAlbumSaveDTO dto) {
        photoAlbumService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除相册。
     *
     * @param id 相册ID
     * @return 操作结果
     */
    @Operation(summary = "删除相册", description = "逻辑删除；相册下存在未删除照片时禁止删除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "相册ID", required = true, example = "1")
            @PathVariable @Positive(message = "相册ID必须为正整数") Long id) {
        photoAlbumService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     *
     * @param id  相册ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "相册状态切换", description = "隐藏后相册及其下照片均对前台不可见")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "相册ID", required = true, example = "1")
            @PathVariable @Positive(message = "相册ID必须为正整数") Long id,
            @Valid @RequestBody StatusDTO dto) {
        photoAlbumService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }
}
