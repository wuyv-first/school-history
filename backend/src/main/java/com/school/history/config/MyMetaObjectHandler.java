package com.school.history.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 公共字段自动填充处理器。
 *
 * <p>插入时填充 createTime / updateTime，更新时刷新 updateTime。
 * 使用条件：实体类对应字段需标注 {@code @TableField(fill = FieldFill.INSERT)} 或
 * {@code FieldFill.INSERT_UPDATE}（代码生成后可统一补注解）。
 * 数据库层同时保留了 DEFAULT CURRENT_TIMESTAMP / ON UPDATE 兜底，二者不冲突。</p>
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    private static final String FIELD_CREATE_TIME = "createTime";

    private static final String FIELD_UPDATE_TIME = "updateTime";

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        // strictInsertFill 仅在字段为空时填充，避免覆盖调用方显式传入的值
        this.strictInsertFill(metaObject, FIELD_CREATE_TIME, LocalDateTime.class, now);
        this.strictInsertFill(metaObject, FIELD_UPDATE_TIME, LocalDateTime.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, FIELD_UPDATE_TIME, LocalDateTime.class, LocalDateTime.now());
    }
}
