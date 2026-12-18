package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户信息视图对象（当前登录用户 / 登录返回）。
 *
 * <p>不包含密码字段；角色以 roleCode 返回（前端据此做菜单与按钮级控制），
 * permissions 为该用户全部权限标识（如 admin:article:add）。</p>
 */
@Data
@Schema(description = "用户信息")
public class UserInfoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "用户名", example = "admin")
    private String username;

    @Schema(description = "昵称", example = "超级管理员")
    private String nickname;

    @Schema(description = "头像URL")
    private String avatar;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "状态：1-正常 0-禁用", example = "1")
    private Integer status;

    @Schema(description = "角色编码列表", example = "[\"SUPER_ADMIN\"]")
    private List<String> roles;

    @Schema(description = "角色名称列表", example = "[\"超级管理员\"]")
    private List<String> roleNames;

    @Schema(description = "权限标识列表，前端用于按钮级隐藏", example = "[\"admin:article:add\"]")
    private List<String> permissions;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginTime;
}
