package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.RolePermissionDTO;
import com.school.history.dto.RoleQueryDTO;
import com.school.history.dto.RoleSaveDTO;
import com.school.history.dto.RoleStatusDTO;
import com.school.history.service.SysRoleService;
import com.school.history.vo.RoleVO;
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
 * 角色管理 · 后台接口。
 *
 * <p>权限：仅超级管理员（SUPER_ADMIN）。SUPER_ADMIN 角色本身受保护：
 * 不可删除、不可禁用、权限不可修改。</p>
 */
@Tag(name = "22-角色管理(后台)", description = "角色增删改查、状态切换与权限分配")
@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminRoleController {

    private final SysRoleService sysRoleService;

    /**
     * 角色分页列表。
     *
     * @param query 关键词与状态
     * @return 分页结果（含已分配权限ID与绑定用户数）
     */
    @Operation(summary = "角色分页列表", description = "支持角色名称/编码关键词与状态筛选，返回权限ID与绑定用户数")
    @GetMapping
    public Result<PageResult<RoleVO>> page(@Valid RoleQueryDTO query) {
        return Result.ok(sysRoleService.page(query));
    }

    /**
     * 启用中的角色列表（下拉用，不分页）。
     *
     * @return 角色列表
     */
    @Operation(summary = "角色下拉列表", description = "返回全部启用角色，供用户新增/编辑时选择角色")
    @GetMapping("/options")
    public Result<List<RoleVO>> options() {
        return Result.ok(sysRoleService.listEnabledRoles());
    }

    /**
     * 新增角色。
     *
     * @param dto 角色信息
     * @return 新角色ID
     */
    @Operation(summary = "新增角色", description = "角色编码全局唯一且创建后不可修改")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody RoleSaveDTO dto) {
        return Result.ok("新增成功", sysRoleService.create(dto));
    }

    /**
     * 编辑角色。
     *
     * @param id  角色ID
     * @param dto 角色信息
     * @return 操作结果
     */
    @Operation(summary = "编辑角色", description = "角色编码不可修改；超级管理员角色不可禁用")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "角色ID", required = true, example = "2")
            @PathVariable @Positive(message = "角色ID必须为正整数") Long id,
            @Valid @RequestBody RoleSaveDTO dto) {
        sysRoleService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除角色。
     *
     * @param id 角色ID
     * @return 操作结果
     */
    @Operation(summary = "删除角色", description = "逻辑删除并解除权限关联；超级管理员角色不可删除，角色下有用户时禁止删除")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "角色ID", required = true, example = "2")
            @PathVariable @Positive(message = "角色ID必须为正整数") Long id) {
        sysRoleService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 启用 / 禁用角色。
     *
     * @param id  角色ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "角色状态切换", description = "禁用后该角色不再参与鉴权；超级管理员角色不可禁用")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "角色ID", required = true, example = "2")
            @PathVariable @Positive(message = "角色ID必须为正整数") Long id,
            @Valid @RequestBody RoleStatusDTO dto) {
        sysRoleService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }

    /**
     * 分配权限（覆盖式）。
     *
     * @param id  角色ID
     * @param dto 权限ID列表
     * @return 操作结果
     */
    @Operation(summary = "角色分配权限", description = "覆盖式分配：未提交的权限将被逻辑删除；超级管理员角色权限不可修改")
    @PutMapping("/{id}/permissions")
    public Result<Void> assignPermissions(
            @Parameter(description = "角色ID", required = true, example = "2")
            @PathVariable @Positive(message = "角色ID必须为正整数") Long id,
            @Valid @RequestBody RolePermissionDTO dto) {
        sysRoleService.assignPermissions(id, dto.getPermissionIds());
        return Result.ok("权限分配成功", null);
    }
}
