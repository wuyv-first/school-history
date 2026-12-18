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
 * 系统配置实体（键值对），对应表 {@code sys_config}。
 *
 * <p>用于保存站点名称、简介、联系方式等基础信息；{@code isPublic = 1} 的配置项
 * 通过公开接口下发给前台，保存后全局生效。</p>
 */
@Data
@TableName("sys_config")
public class SysConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 配置键，如 siteName */
    private String configKey;

    /** 配置值 */
    private String configValue;

    /** 配置项说明 */
    private String description;

    /** 是否对前台公开：1-公开 0-仅后台 */
    private Integer isPublic;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
