package com.school.history.controller.user;

import com.school.history.common.result.Result;
import com.school.history.dto.PasswordUpdateDTO;
import com.school.history.dto.ProfileUpdateDTO;
import com.school.history.service.SysPermissionService;
import com.school.history.service.SysUserService;
import com.school.history.utils.SecurityUtils;
import com.school.history.vo.MenuVO;
import com.school.history.vo.UserInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 个人中心 · 登录用户接口（/api/user/**，任意已登录角色可访问）。
 *
 * <p>全部操作的数据归属均由 token 解析，不接受前端传入 userId，天然避免越权访问他人数据。</p>
 */
@Tag(name = "02-个人中心(需登录)", description = "当前登录用户的资料、密码与后台菜单")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserProfileController {

    private final SysUserService sysUserService;

    private final SysPermissionService sysPermissionService;

    /**
     * 当前登录用户信息。
     *
     * @return 用户资料 + 角色 + 权限码
     */
    @Operation(summary = "获取当前用户信息", description = "token 无效或过期时返回 401，可用于前端登录态校验")
    @GetMapping("/profile")
    public Result<UserInfoVO> profile() {
        return Result.ok(sysUserService.getCurrentProfile());
    }

    /**
     * 修改当前用户资料。
     *
     * @param dto 昵称、邮箱、手机号、头像
     * @return 操作结果
     */
    @Operation(summary = "修改个人资料", description = "仅可修改本人昵称/邮箱/手机号/头像，不能改状态与角色")
    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody ProfileUpdateDTO dto) {
        sysUserService.updateCurrentProfile(dto);
        return Result.ok("修改成功", null);
    }

    /**
     * 修改当前用户密码。
     *
     * @param dto 旧密码 + 新密码
     * @return 操作结果
     */
    @Operation(summary = "修改密码", description = "必须校验旧密码，新密码以 BCrypt 重新加密")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordUpdateDTO dto) {
        sysUserService.changeCurrentPassword(dto);
        return Result.ok("密码修改成功，请重新登录", null);
    }

    /**
     * 当前用户可见的后台菜单树。
     *
     * @return 目录 + 菜单树
     */
    @Operation(summary = "当前用户菜单树", description = "按角色权限下发后台菜单，前端据此渲染侧边栏（菜单隐藏）")
    @GetMapping("/menus")
    public Result<List<MenuVO>> menus() {
        return Result.ok(sysPermissionService.listMenusByUserId(SecurityUtils.getCurrentUserId()));
    }
}
