package com.school.history.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.school.history.entity.UserCollection;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户收藏数据访问层。
 *
 * <p>表上唯一键为 (user_id, target_type, target_id)，取消收藏只是把 is_deleted 置 1，
 * 再次收藏必须复用原行，因此需要两条绕过逻辑删除的显式 SQL。</p>
 */
public interface UserCollectionMapper extends BaseMapper<UserCollection> {

    /**
     * 查询收藏记录ID，包含已逻辑删除的行。
     *
     * @return 收藏记录ID；从未收藏过时返回 null
     */
    @Select("SELECT id FROM user_collection "
            + "WHERE user_id = #{userId} AND target_type = #{targetType} AND target_id = #{targetId} "
            + "LIMIT 1")
    Long selectIdIncludingDeleted(@Param("userId") Long userId,
                                  @Param("targetType") String targetType,
                                  @Param("targetId") Long targetId);

    /**
     * 复活已取消的收藏记录（is_deleted 置回 0），避免唯一键冲突。
     *
     * @param id 收藏记录ID
     * @return 影响行数
     */
    @Update("UPDATE user_collection SET is_deleted = 0, update_time = NOW() WHERE id = #{id}")
    int reviveById(@Param("id") Long id);
}
