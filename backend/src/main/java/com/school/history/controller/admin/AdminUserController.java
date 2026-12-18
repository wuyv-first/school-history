package com.school.history.controller.admin;

import com.school.history.common.result.PageResult;
import com.school.history.common.result.Result;
import com.school.history.dto.AdminUserSaveDTO;
import com.school.history.dto.ResetPasswordDTO;
import com.school.history.dto.UserQueryDTO;
import com.school.history.dto.UserRoleDTO;
import com.school.history.dto.UserStatusDTO;
import com.school.history.service.SysUserService;
import com.school.history.vo.UserListVO;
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
 * 用户管理 · 后台接口。
 *
 * <p>权限：仅超级管理员（SUPER_ADMIN）。URL 级 /api/admin/** 已要求内容管理员及以上，
 * 此处按最小权限原则进一步收紧到超级管理员（与权限种子数据中的系统管理菜单一致）。</p>
 */
@Tag(name = "21-用户管理(后台)", description = "用户新增、编辑、逻辑删除、分页查询、状态切换、重置密码与角色分配")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminUserController {

    private final SysUserService sysUserService;

    /**
     * 用户分页列表。
     *
     * @param query 关键词、状态、角色与分页参数
     * @return 分页结果
     */
    @Operation(summary = "用户分页列表", description = "支持用户名/昵称关键词、状态、角色编码筛选")
    @GetMapping
    public Result<PageResult<UserListVO>> page(@Valid UserQueryDTO query) {
        return Result.ok(sysUserService.page(query));
    }

    /**
     * 新增用户。
     *
     * @param dto 用户信息
     * @return 新用户ID
     */
    @Operation(summary = "新增用户", description = "用户名唯一，初始密码 BCrypt 加密，角色至少选择一个")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody AdminUserSaveDTO dto) {
        return Result.ok("新增成功", sysUserService.create(dto));
    }

    /**
     * 编辑用户。
     *
     * @param id  用户ID
     * @param dto 用户信息
     * @return 操作结果
     */
    @Operation(summary = "编辑用户", description = "不可修改用户名与密码（改密走重置密码接口）；不能修改自己的角色")
    @PutMapping("/{id}")
    public Result<Void> update(
            @Parameter(description = "用户ID", required = true, example = "2")
            @PathVariable @Positive(message = "用户ID必须为正整数") Long id,
            @Valid @RequestBody AdminUserSaveDTO dto) {
        sysUserService.update(id, dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 逻辑删除用户。
     *
     * @param id 用户ID
     * @return 操作结果
     */
    @Operation(summary = "删除用户", description = "逻辑删除并同步解除角色关联；禁止删除当前登录账号")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "用户ID", required = true, example = "2")
            @PathVariable @Positive(message = "用户ID必须为正整数") Long id) {
        sysUserService.delete(id);
        return Result.ok("删除成功", null);
    }

    /**
     * 启用 / 禁用用户。
     *
     * @param id  用户ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "用户状态切换", description = "禁用后该账号无法登录；禁止禁用当前登录账号")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @Parameter(description = "用户ID", required = true, example = "2")
            @PathVariable @Positive(message = "用户ID必须为正整数") Long id,
            @Valid @RequestBody UserStatusDTO dto) {
        sysUserService.updateStatus(id, dto.getStatus());
        return Result.ok("状态更新成功", null);
    }

    /**
     * 重置用户密码。
     *
     * @param id  用户ID
     * @param dto 新密码
     * @return 操作结果
     */
    @Operation(summary = "重置用户密码", description = "管理员直接设置新密码，服务端 BCrypt 加密后入库")
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(
            @Parameter(description = "用户ID", required = true, example = "2")
            @PathVariable @Positive(message = "用户ID必须为正整数") Long id,
            @Valid @RequestBody ResetPasswordDTO dto) {
        sysUserService.resetPassword(id, dto.getNewPassword());
        return Result.ok("密码重置成功", null);
    }

    /**
     * 分配角色（覆盖式）。
     *
     * @param id  用户ID
     * @param dto 角色ID列表
     * @return 操作结果
     */
    @Operation(summary = "分配角色", description = "覆盖式分配：未提交的角色将被逻辑删除；不能修改自己的角色")
    @PutMapping("/{id}/roles")
    public Result<Void> assignRoles(
            @Parameter(description = "用户ID", required = true, example = "2")
            @PathVariable @Positive(message = "用户ID必须为正整数") Long id,
            @Valid @RequestBody UserRoleDTO dto) {
        sysUserService.assignRoles(id, dto.getRoleIds());
        return Result.ok("角色分配成功", null);
    }
}
