package com.school.history.common.exception;

import com.school.history.common.result.Result;
import com.school.history.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理器。
 *
 * <p>把 Controller / Service 抛出的各类异常统一转换为 {@link Result}，
 * 保证前端拿到的永远是 { code, message, data } 结构，同时避免堆栈信息外泄。</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 业务异常：属于可预期的流程分支，只记录 warn 日志。
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e, HttpServletRequest request) {
        log.warn("业务异常 | uri={} | code={} | message={}", request.getRequestURI(), e.getCode(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * @RequestBody 参数校验失败。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        String message = buildValidationMessage(e.getBindingResult());
        log.warn("参数校验失败 | {}", message);
        return Result.fail(ResultCode.PARAM_ERROR, message);
    }

    /**
     * 表单/查询参数绑定校验失败。
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        String message = buildValidationMessage(e.getBindingResult());
        log.warn("参数绑定失败 | {}", message);
        return Result.fail(ResultCode.PARAM_ERROR, message);
    }

    /**
     * 方法参数上的约束注解校验失败（如 @RequestParam 上加 @Min）。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolation(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .findFirst()
                .map(violation -> violation.getMessage())
                .orElse(ResultCode.PARAM_ERROR.getMessage());
        log.warn("参数约束校验失败 | {}", message);
        return Result.fail(ResultCode.PARAM_ERROR, message);
    }

    /**
     * 必填请求参数缺失。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingParameter(MissingServletRequestParameterException e) {
        return Result.fail(ResultCode.PARAM_ERROR, "缺少必填参数：" + e.getParameterName());
    }

    /**
     * 请求参数类型不匹配（如把字符串传给 Long 型 id）。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.fail(ResultCode.PARAM_ERROR, "参数类型不正确：" + e.getName());
    }

    /**
     * 请求体无法解析（JSON 格式错误、枚举值不合法等）。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败 | {}", e.getMessage());
        return Result.fail(ResultCode.PARAM_ERROR, "请求体格式错误，请检查 JSON 结构");
    }

    /**
     * 请求方法不支持。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return Result.fail(ResultCode.METHOD_NOT_ALLOWED, "请求方法不支持：" + e.getMethod());
    }

    /**
     * 静态资源/接口路径不存在。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFound(NoResourceFoundException e) {
        return Result.fail(ResultCode.NOT_FOUND, "请求的资源不存在：" + e.getResourcePath());
    }

    /**
     * 权限不足（@PreAuthorize 校验不通过）。
     */
    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDenied(AccessDeniedException e) {
        log.warn("权限不足 | {}", e.getMessage());
        return Result.fail(ResultCode.FORBIDDEN);
    }

    /**
     * 上传文件超过容器限制（multipart max-file-size / max-request-size）。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        log.warn("上传文件超过容器限制 | {}", e.getMessage());
        return Result.fail(ResultCode.PARAM_ERROR, "上传文件过大，请压缩后重试");
    }

    /**
     * 兜底异常：非预期错误，记录 error 日志并返回通用提示，不暴露内部细节。
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e, HttpServletRequest request) {
        log.error("系统异常 | uri={}", request.getRequestURI(), e);
        return Result.fail(ResultCode.SYSTEM_ERROR);
    }

    /**
     * 提取第一条校验失败的提示；注解已写明完整文案时直接使用，否则回退到「字段名 + 参数不合法」。
     */
    private String buildValidationMessage(BindingResult bindingResult) {
        FieldError fieldError = bindingResult.getFieldError();
        if (fieldError == null) {
            return ResultCode.PARAM_ERROR.getMessage();
        }
        String defaultMessage = fieldError.getDefaultMessage();
        return defaultMessage == null ? fieldError.getField() + " 参数不合法" : defaultMessage;
    }
}
