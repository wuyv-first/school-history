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
 * 权限实体，对应数据库表 {@code sys_permission}。
 *
 * <p>权限表同时承担后台菜单数据源职责：permType 1-目录 / 2-菜单 / 3-按钮，
 * 目录与菜单通过 path/component/icon 驱动前端菜单渲染，按钮通过 permCode 驱动按钮级隐藏。</p>
 */
@Data
@TableName("sys_permission")
public class SysPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 父级权限ID，0 表示顶级 */
    private Long parentId;

    /** 权限名称（菜单名称） */
    private String permName;

    /** 权限标识，如 admin:article:list */
    private String permCode;

    /** 权限类型：1-目录 2-菜单 3-按钮 */
    private Integer permType;

    /** 前端路由路径 */
    private String path;

    /** 前端组件路径 */
    private String component;

    /** 菜单图标 */
    private String icon;

    /** 同级排序值 */
    private Integer sort;

    /** 状态：1-启用 0-禁用 */
    private Integer status;

    /** 创建时间（自动填充） */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间（自动填充） */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除标记：0-正常 1-已删除 */
    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
