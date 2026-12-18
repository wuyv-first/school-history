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
 * 校史投稿实体，对应表 {@code contribution}。
 *
 * <p>投稿提交后默认待审核（audit_status=0）；审核通过时可选择转为文章草稿（记录 article_id 溯源）。</p>
 */
@Data
@TableName("contribution")
public class Contribution implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 投稿用户ID，关联 sys_user.id */
    private Long userId;

    /** 投稿标题 */
    private String title;

    /** 投稿正文 */
    private String content;

    /** 联系方式（便于核实） */
    private String contact;

    /** 附件/图片URL */
    private String attachUrl;

    /** 审核状态：0-待审核 1-通过 2-驳回 */
    private Integer auditStatus;

    /** 审核备注（驳回原因） */
    private String auditRemark;

    /** 审核人ID */
    private Long auditorId;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 审核通过转为文章后的文章ID */
    private Long articleId;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
