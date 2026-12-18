package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.PermissionQueryDTO;
import com.school.history.dto.PermissionSaveDTO;
import com.school.history.dto.PermissionStatusDTO;
import com.school.history.service.SysPermissionService;
import com.school.history.vo.MenuVO;
import com.school.history.vo.PermissionVO;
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

import java.util.List;

/**
 * 权限管理 · 后台接口。
 *
 * <p>权限：仅超级管理员（SUPER_ADMIN）。删除受保护：存在子权限或被角色引用时禁止删除。</p>
 */
@Tag(name = "23-权限管理(后台)", description = "权限树查询、权限增删改与状态切换")
@RestController
@RequestMapping("/api/admin/permissions")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminPermissionController {

    private final SysPermissionService sysPermissionService;

    /**
     * 全量权限树（含按钮）。
     *
     * @return 权限树
     */
    @Operation(summary = "权限树", description = "返回全部目录/菜单/按钮权限，供角色授权与权限管理页展示")
    @GetMapping("/tree")
    public Result<List<MenuVO>> tree() {
        return Result.ok(sysPermissionService.listAllPermissionTree());
    }

    /**
     * 权限分页列表。
     *
     * @param query 关键词、类型、状态
     * @return 分页结果（平铺，不含子节点）
     */
    @Operation(summary = "权限分页列表", description = "支持权限名称/标识关键词、类型、状态筛选，按父级与排序值升序")
    @GetMapping
    public Result<PageResult<PermissionVO>> page(@Valid PermissionQueryDTO query) {
        return Result.ok(sysPermissionService.page(query));
    }

    /**
     * 新增权限。
     *
     * @param dto 权限信息
     * @return 新权限ID
     */
    @Operation(summary = "新增权限", description = "权限标识全局唯一；父级必须存在且不能形成环")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody PermissionSaveDTO dto) {
        return Result.ok("新增成功", sysPermissionService.create(dto));
    }

    /**
     * 编辑权限。
     *
     * @param id  权限ID
     * @param dto 权限信息
     * @return 操作结果
     */
    @Operation(summary = "编辑权限", description = "可调整父级、名称、路径、排序与状态；父级不能是自己或自己的子权限")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "权限ID", required = true, example = "3")
            @PathVariable @Positive(message = "权限ID必须为正整数") Long id,
            @Valid @RequestBody PermissionSaveDTO dto) {
        sysPermissionService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除权限。
     *
     * @param id 权限ID
     * @return 操作结果
     */
    @Operation(summary = "删除权限", description = "存在子权限或被角色引用时禁止删除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "权限ID", required = true, example = "3")
            @PathVariable @Positive(message = "权限ID必须为正整数") Long id) {
        sysPermissionService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 启用 / 禁用权限。
     *
     * @param id  权限ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "权限状态切换", description = "禁用后该权限不再随角色下发到菜单与按钮")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "权限ID", required = true, example = "3")
            @PathVariable @Positive(message = "权限ID必须为正整数") Long id,
            @Valid @RequestBody PermissionStatusDTO dto) {
        sysPermissionService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }
}
