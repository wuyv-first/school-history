package com.school.history.controller.admin;

import com.school.history.common.result.Result;
import com.school.history.dto.CategorySaveDTO;
import com.school.history.service.CategoryService;
import com.school.history.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文章分类 · 后台管理接口。
 *
 * <p>权限：内容管理员（CONTENT_ADMIN）及以上角色可访问。</p>
 */
@Tag(name = "20-文章管理(后台)", description = "分类维护与文章内容管理")
@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CONTENT_ADMIN')")
public class CategoryAdminController {

    private final CategoryService categoryService;

    /**
     * 分类列表（含停用，附带文章数）。
     *
     * @param keyword 名称关键词，可为空
     * @return 分类列表
     */
    @Operation(summary = "分类列表", description = "返回全部未删除分类，可按名称关键词模糊查询，并统计分类下文章数")
    @GetMapping
    public Result<List<CategoryVO>> list(
            @Parameter(description = "分类名称关键词", example = "校史")
            @RequestParam(required = false) @Size(max = 50, message = "关键词长度不能超过 50") String keyword) {
        return Result.ok(categoryService.listForAdmin(keyword));
    }

    /**
     * 新增分类。
     *
     * @param dto 分类内容
     * @return 新分类ID
     */
    @Operation(summary = "新增分类", description = "分类名称唯一，重名时返回业务错误")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody CategorySaveDTO dto) {
        return Result.ok("新增成功", categoryService.create(dto));
    }

    /**
     * 编辑分类。
     *
     * @param id  分类ID
     * @param dto 分类内容
     * @return 操作结果
     */
    @Operation(summary = "编辑分类", description = "按ID更新分类，名称与其他分类重名时拒绝")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "分类ID", required = true, example = "1")
            @PathVariable @Positive(message = "分类ID必须为正整数") Long id,
            @Valid @RequestBody CategorySaveDTO dto) {
        categoryService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除分类。
     *
     * @param id 分类ID
     * @return 操作结果
     */
    @Operation(summary = "删除分类", description = "逻辑删除；分类下存在未删除文章时禁止删除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "分类ID", required = true, example = "1")
            @PathVariable @Positive(message = "分类ID必须为正整数") Long id) {
        categoryService.delete(id);
        return Result.ok("删除成功", null);
    }
}
