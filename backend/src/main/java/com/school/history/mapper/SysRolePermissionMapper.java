package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.SysRolePermission;
import org.apache.ibatis.annotations.Param;

/**
 * 角色权限关联数据访问层。
 */
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {

    /**
     * 授予权限：不存在则插入，存在（含已逻辑删除）则复活原行。
     *
     * <p>唯一键为 (role_id, permission_id)，逻辑删除后无法直接 INSERT，
     * 因此用 ON DUPLICATE KEY UPDATE 复用原行并置 is_deleted = 0。</p>
     *
     * @param roleId       角色ID
     * @param permissionId 权限ID
     * @return 影响行数
     */
    int insertOrRevive(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);
}
