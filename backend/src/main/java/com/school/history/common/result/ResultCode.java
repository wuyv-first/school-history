package com.school.history.common.result;

import lombok.Getter;

/**
 * 业务状态码枚举。
 *
 * <p>200 段对齐 HTTP 语义；业务自定义错误统一使用 6xx 段，避免与协议状态码混淆。</p>
 */
@Getter
public enum ResultCode {

    /** 请求成功 */
    SUCCESS(200, "操作成功"),

    /** 参数校验不通过 */
    PARAM_ERROR(400, "请求参数不合法"),

    /** 未登录或 token 失效 */
    UNAUTHORIZED(401, "未登录或登录状态已过期"),

    /** 已登录但角色/权限不足 */
    FORBIDDEN(403, "没有访问该资源的权限"),

    /** 资源不存在 */
    NOT_FOUND(404, "请求的资源不存在"),

    /** 请求方法不支持 */
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),

    /** 系统内部异常（不向外暴露堆栈细节） */
    SYSTEM_ERROR(500, "系统内部错误，请稍后重试"),

    /** 业务处理失败（如状态流转非法、数据已存在等） */
    BUSINESS_ERROR(600, "业务处理失败");

    private final Integer code;

    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
