package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.SysPermission;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 权限数据访问层。
 */
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 查询某用户通过角色获得的全部启用权限（已按角色去重）。
     *
     * <p>关联链路：sys_user_role → sys_role_permission → sys_permission。</p>
     *
     * @param userId 用户ID
     * @return 权限列表，按类型与排序值升序
     */
    List<SysPermission> selectByUserId(@Param("userId") Long userId);
}
