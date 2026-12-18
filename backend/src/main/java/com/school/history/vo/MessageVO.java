package com.school.history.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 校友留言视图对象（前台公开列表、个人中心、后台审核共用）。
 */
@Data
@Schema(description = "校友留言")
public class MessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "留言ID", example = "1")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @Schema(description = "留言用户ID", example = "2")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    @Schema(description = "留言用户昵称", example = "1978 届校友")
    private String nickname;

    @Schema(description = "留言用户头像URL")
    private String avatar;

    @Schema(description = "留言内容", example = "祝母校越来越好")
    private String content;

    @Schema(description = "审核状态：0-待审核 1-通过 2-驳回", example = "1")
    private Integer auditStatus;

    @Schema(description = "审核备注（驳回原因）", example = "内容与校史无关")
    private String auditRemark;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "提交时间")
    private LocalDateTime createTime;
}
