package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 角色视图对象。
 */
@Data
@Schema(description = "角色信息")
public class RoleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID", example = "3")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "角色编码", example = "USER")
    private String roleCode;

    @Schema(description = "角色名称", example = "普通用户")
    private String roleName;

    @Schema(description = "角色描述")
    private String description;

    @Schema(description = "排序值", example = "3")
    private Integer sort;

    @Schema(description = "状态：1-启用 0-禁用", example = "1")
    private Integer status;

    @Schema(description = "该角色已分配的权限ID列表（后台列表返回，授权回显用）", example = "[\"1\",\"2\"]")
    @JsonSerialize(contentUsing = ToStringSerializer.class)
    private java.util.List<Long> permissionIds;

    @Schema(description = "绑定该角色的用户数（后台列表返回，删除保护提示用）", example = "1")
    private Long userCount;
}
