/**
 * 实体层。
 *
 * <p>与数据库表一一对应（表名下划线、实体字段小驼峰），统一继承公共字段
 * id / createTime / updateTime / isDeleted。建议由 {@code utils.CodeGenerator} 生成后微调，
 * 禁止在实体中编写业务逻辑。</p>
 */
package com.school.history.entity;
