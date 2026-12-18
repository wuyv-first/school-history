package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 后台菜单视图对象（树形结构）。
 *
 * <p>由 sys_permission 中 permType 为 1（目录）/ 2（菜单）的记录构建，供前端渲染侧边菜单。</p>
 */
@Data
@Schema(description = "后台菜单节点")
public class MenuVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "菜单ID", example = "2")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "父级ID，0 表示顶级", example = "0")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;

    @Schema(description = "菜单名称", example = "内容管理")
    private String permName;

    @Schema(description = "权限标识", example = "admin:content:view")
    private String permCode;

    @Schema(description = "类型：1-目录 2-菜单", example = "1")
    private Integer permType;

    @Schema(description = "前端路由路径", example = "/admin/content")
    private String path;

    @Schema(description = "前端组件路径")
    private String component;

    @Schema(description = "菜单图标", example = "Document")
    private String icon;

    @Schema(description = "排序值", example = "2")
    private Integer sort;

    @Schema(description = "子菜单")
    private List<MenuVO> children = new ArrayList<>();
}
