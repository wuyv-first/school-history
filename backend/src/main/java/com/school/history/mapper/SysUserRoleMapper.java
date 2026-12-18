package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.SysUserRole;
import org.apache.ibatis.annotations.Param;

/**
 * 用户角色关联数据访问层。
 */
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 授予角色：不存在则插入，存在（含已逻辑删除）则复活原行。
     *
     * <p>关联表唯一键为 (user_id, role_id)，逻辑删除后无法直接 INSERT，
     * 因此用 ON DUPLICATE KEY UPDATE 复用原行并置 is_deleted = 0。</p>
     *
     * @param userId 用户ID
     * @param roleId 角色ID
     * @return 影响行数
     */
    int insertOrRevive(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
