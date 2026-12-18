package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.AdminUserSaveDTO;
import com.school.history.dto.PasswordUpdateDTO;
import com.school.history.dto.ProfileUpdateDTO;
import com.school.history.dto.UserQueryDTO;
import com.school.history.vo.UserInfoVO;
import com.school.history.vo.UserListVO;

import java.util.List;

/**
 * 用户业务接口。
 *
 * <p>归属校验约定：所有"本人"操作（资料、密码）都从 SecurityContext 解析当前用户，
 * 不接受前端传入 userId，从根上避免越权改他人数据。</p>
 */
public interface SysUserService {

    /**
     * 后台用户分页列表（支持关键词、状态、角色筛选）。
     */
    PageResult<UserListVO> page(UserQueryDTO query);

    /**
     * 后台新增用户。
     */
    Long create(AdminUserSaveDTO dto);

    /**
     * 后台编辑用户（用户名与密码不在此接口修改）。
     */
    void update(Long id, AdminUserSaveDTO dto);

    /**
     * 逻辑删除用户；禁止删除当前登录账号。
     */
    void delete(Long id);

    /**
     * 启用/禁用用户；禁止禁用当前登录账号。
     */
    void updateStatus(Long id, Integer status);

    /**
     * 管理员重置指定用户密码（BCrypt 重新加密）。
     */
    void resetPassword(Long id, String newPassword);

    /**
     * 覆盖式分配角色。
     */
    void assignRoles(Long id, List<Long> roleIds);

    /**
     * 当前登录用户的资料（含角色与权限码）。
     */
    UserInfoVO getCurrentProfile();

    /**
     * 修改当前登录用户的资料。
     */
    void updateCurrentProfile(ProfileUpdateDTO dto);

    /**
     * 修改当前登录用户的密码（需校验旧密码）。
     */
    void changeCurrentPassword(PasswordUpdateDTO dto);
}
