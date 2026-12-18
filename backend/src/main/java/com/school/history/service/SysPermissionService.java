package com.school.history.service;

import com.school.history.common.result.PageResult;
import com.school.history.dto.PermissionQueryDTO;
import com.school.history.dto.PermissionSaveDTO;
import com.school.history.vo.MenuVO;
import com.school.history.vo.PermissionVO;

import java.util.List;

/**
 * 权限与菜单业务接口。
 */
public interface SysPermissionService {

    /**
     * 查询某用户全部权限标识（如 admin:article:add），用于前端按钮级隐藏。
     */
    List<String> listPermCodesByUserId(Long userId);

    /**
     * 查询某用户可见的后台菜单树（仅目录与菜单，不含按钮）。
     */
    List<MenuVO> listMenusByUserId(Long userId);

    /**
     * 全量权限树（含按钮）。
     */
    List<MenuVO> listAllPermissionTree();

    /**
     * 权限分页列表（支持关键词、类型、状态筛选）。
     */
    PageResult<PermissionVO> page(PermissionQueryDTO query);

    /**
     * 新增权限，返回主键。
     */
    Long create(PermissionSaveDTO dto);

    /**
     * 编辑权限（权限标识不可与其他权限重复）。
     */
    void update(Long id, PermissionSaveDTO dto);

    /**
     * 逻辑删除权限；存在子权限或被角色引用时禁止删除。
     */
    void delete(Long id);

    /**
     * 启用/禁用权限。
     */
    void updateStatus(Long id, Integer status);
}
