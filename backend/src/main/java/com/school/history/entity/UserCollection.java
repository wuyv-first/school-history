package com.school.history.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户收藏实体，对应表 {@code user_collection}（多态关联：文章 / 图片 / 时间轴事件）。
 *
 * <p>表上存在唯一键 (user_id, target_type, target_id)，取消收藏为逻辑删除；
 * 再次收藏同一对象时复用原行并把 is_deleted 置回 0，避免唯一键冲突。</p>
 */
@Data
@TableName("user_collection")
public class UserCollection implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 收藏用户ID，关联 sys_user.id */
    private Long userId;

    /** 收藏目标类型：ARTICLE-文章 PHOTO-图片 EVENT-时间轴事件 */
    private String targetType;

    /** 收藏目标ID（按 targetType 解释） */
    private Long targetId;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
