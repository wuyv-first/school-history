package com.school.history.common.exception;

import com.school.history.common.result.ResultCode;
import lombok.Getter;

/**
 * 业务异常。
 *
 * <p>Service 层校验失败（数据不存在、状态流转非法、重复提交等）统一抛出本异常，
 * 由 {@link GlobalExceptionHandler} 捕获后转换为统一返回体，避免在业务代码中到处写 if-return。</p>
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务状态码，默认 600（BUSINESS_ERROR） */
    private final Integer code;

    public BusinessException(String message) {
        super(message);
        this.code = ResultCode.BUSINESS_ERROR.getCode();
    }

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
