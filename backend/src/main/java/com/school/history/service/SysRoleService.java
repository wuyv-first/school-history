package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.RoleQueryDTO;
import com.school.history.dto.RoleSaveDTO;
import com.school.history.vo.RoleVO;

import java.util.List;

/**
 * 角色业务接口。
 *
 * <p>保护规则：SUPER_ADMIN 为系统内置超级管理员角色，不可删除、不可禁用、不可修改权限，
 * 避免系统失去唯一管理入口。</p>
 */
public interface SysRoleService {

    /**
     * 角色分页列表（支持关键词与状态筛选，含权限ID与用户数）。
     */
    PageResult<RoleVO> page(RoleQueryDTO query);

    /**
     * 全部启用中的角色（下拉用）。
     */
    List<RoleVO> listEnabledRoles();

    /**
     * 新增角色，返回主键。
     */
    Long create(RoleSaveDTO dto);

    /**
     * 编辑角色（角色编码不可修改）。
     */
    void update(Long id, RoleSaveDTO dto);

    /**
     * 逻辑删除角色；存在绑定用户时禁止删除，SUPER_ADMIN 不可删除。
     */
    void delete(Long id);

    /**
     * 启用/禁用角色；SUPER_ADMIN 不可禁用。
     */
    void updateStatus(Long id, Integer status);

    /**
     * 覆盖式分配权限。
     */
    void assignPermissions(Long id, List<Long> permissionIds);

    /**
     * 校验角色ID是否全部存在且启用，返回去重后的角色ID列表。
     */
    List<Long> checkAndNormalizeRoleIds(List<Long> roleIds);
}
