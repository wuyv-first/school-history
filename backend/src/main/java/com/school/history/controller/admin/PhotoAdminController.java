package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.PhotoQueryDTO;
import com.school.history.dto.PhotoSaveDTO;
import com.school.history.dto.StatusDTO;
import com.school.history.service.PhotoService;
import com.school.history.vo.PhotoVO;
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
 * 影像照片 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "25-影像图库管理(后台)", description = "相册与照片的增删改查、状态切换")
@RestController
@RequestMapping("/api/admin/photos")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class PhotoAdminController {

    private final PhotoService photoService;

    /**
     * 后台照片分页列表。
     *
     * @param query 关键词、相册ID、状态、分页参数
     * @return 分页结果（含隐藏数据）
     */
    @Operation(summary = "照片分页列表", description = "可按相册与状态筛选，返回全部未删除照片并回填相册名称")
    @GetMapping
    public Result<PageResult<PhotoVO>> page(@Valid PhotoQueryDTO query) {
        return Result.ok(photoService.pageForAdmin(query));
    }

    /**
     * 新增照片。
     *
     * @param dto 照片内容
     * @return 新照片ID
     */
    @Operation(summary = "新增照片", description = "所属相册必须存在，图片地址必填")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody PhotoSaveDTO dto) {
        return Result.ok("新增成功", photoService.create(dto));
    }

    /**
     * 编辑照片。
     *
     * @param id  照片ID
     * @param dto 照片内容
     * @return 操作结果
     */
    @Operation(summary = "编辑照片", description = "按ID更新照片，照片或相册不存在时返回对应业务错误")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "照片ID", required = true, example = "1")
            @PathVariable @Positive(message = "照片ID必须为正整数") Long id,
            @Valid @RequestBody PhotoSaveDTO dto) {
        photoService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除照片。
     *
     * @param id 照片ID
     * @return 操作结果
     */
    @Operation(summary = "删除照片", description = "逻辑删除（is_deleted 置 1），数据不做物理清除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "照片ID", required = true, example = "1")
            @PathVariable @Positive(message = "照片ID必须为正整数") Long id) {
        photoService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 状态切换（展示 ⇄ 隐藏）。
     *
     * @param id  照片ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "照片状态切换", description = "隐藏后照片对前台不可见")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "照片ID", required = true, example = "1")
            @PathVariable @Positive(message = "照片ID必须为正整数") Long id,
            @Valid @RequestBody StatusDTO dto) {
        photoService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }
}
