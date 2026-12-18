/**
 * 请求参数对象（Data Transfer Object）。
 *
 * <p>用于接收前端入参：登录/注册/新增/修改/分页查询等。统一规则：</p>
 * <ul>
 *   <li>分页参数固定 pageNum / pageSize；</li>
 *   <li>字段使用包装类型，配合 {@code @NotBlank/@NotNull/@Size} 做参数校验；</li>
 *   <li>禁止直接使用 entity 接收前端入参。</li>
 * </ul>
 */
package com.school.history.dto;
