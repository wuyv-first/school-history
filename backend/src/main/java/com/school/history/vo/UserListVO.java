package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 后台用户列表项视图对象。
 */
@Data
@Schema(description = "后台用户列表项")
public class UserListVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "用户名", example = "admin")
    private String username;

    @Schema(description = "昵称", example = "超级管理员")
    private String nickname;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "状态：1-正常 0-禁用", example = "1")
    private Integer status;

    @Schema(description = "角色ID列表（编辑回显用）", example = "[\"1\"]")
    @JsonSerialize(contentUsing = ToStringSerializer.class)
    private List<Long> roleIds;

    @Schema(description = "角色名称列表", example = "[\"超级管理员\"]")
    private List<String> roleNames;

    @Schema(description = "最后登录时间")
    private LocalDateTime lastLoginTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
