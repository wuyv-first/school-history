package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 权限视图对象（树形节点，含按钮）。
 */
@Data
@Schema(description = "权限信息")
public class PermissionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "权限ID", example = "3")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "父级ID，0 表示顶级", example = "2")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;

    @Schema(description = "权限名称", example = "文章管理")
    private String permName;

    @Schema(description = "权限标识", example = "admin:article:list")
    private String permCode;

    @Schema(description = "类型：1-目录 2-菜单 3-按钮", example = "2")
    private Integer permType;

    @Schema(description = "前端路由路径", example = "/admin/content/article")
    private String path;

    @Schema(description = "前端组件路径", example = "admin/content/ArticleList")
    private String component;

    @Schema(description = "菜单图标", example = "Tickets")
    private String icon;

    @Schema(description = "排序值", example = "1")
    private Integer sort;

    @Schema(description = "状态：1-启用 0-禁用", example = "1")
    private Integer status;

    @Schema(description = "子权限")
    private List<PermissionVO> children = new ArrayList<>();
}
