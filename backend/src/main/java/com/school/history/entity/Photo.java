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
 * 照片实体，对应表 {@code photo}（影像图库明细，归属某个相册）。
 */
@Data
@TableName("photo")
public class Photo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 相册ID，关联 photo_album.id */
    private Long albumId;

    /** 图片标题 */
    private String title;

    /** 图片URL */
    private String imageUrl;

    /** 图片说明 */
    private String description;

    /** 拍摄年份 */
    private Integer shootYear;

    /** 相册内排序值（升序） */
    private Integer sort;

    /** 状态：1-展示 0-隐藏 */
    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("is_deleted")
    private Integer isDeleted;
}
