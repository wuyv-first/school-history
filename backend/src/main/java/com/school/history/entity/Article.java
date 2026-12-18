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
 * 文章资讯实体，对应数据库表 {@code article}。
 *
 * <p>注意：</p>
 * <ul>
 *   <li>删除为逻辑删除（is_deleted 0/1），由 {@link TableLogic} + 全局配置生效，禁止物理删除；</li>
 *   <li>createTime / updateTime 由 {@code MyMetaObjectHandler} 自动填充；</li>
 *   <li>status：0 草稿、1 已发布，前台只允许看到已发布数据。</li>
 * </ul>
 */
@Data
@TableName("article")
public class Article implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 文章标题 */
    private String title;

    /** 分类ID，关联 category.id */
    private Long categoryId;

    /** 封面图URL */
    private String coverUrl;

    /** 摘要（列表展示） */
    private String summary;

    /** 正文内容（纯文本，前端按换行渲染） */
    private String content;

    /** 作者/来源 */
    private String author;

    /** 状态：0-草稿 1-已发布 */
    private Integer status;

    /** 浏览次数 */
    private Integer viewCount;

    /** 是否置顶：1-是 0-否 */
    private Integer isTop;

    /** 发布时间 */
    private LocalDateTime publishTime;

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
