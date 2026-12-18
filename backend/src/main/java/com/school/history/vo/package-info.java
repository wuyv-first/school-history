/**
 * 响应视图对象（View Object）。
 *
 * <p>用于向前端输出数据：列表项、详情、登录结果等。统一规则：</p>
 * <ul>
 *   <li>不得直接返回 entity，避免密码、逻辑删除标记等敏感字段外泄；</li>
 *   <li>Long 型主键建议在此层统一转为 String，规避前端 JS 精度丢失；</li>
 *   <li>字段命名小驼峰，与前端 {@code src/types} 定义一一对应。</li>
 * </ul>
 */
package com.school.history.vo;
