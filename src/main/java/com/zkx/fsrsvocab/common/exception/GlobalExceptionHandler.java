package com.zkx.fsrsvocab.common.exception;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;
/**
 * GlobalExceptionHandler：全局异常处理器。
 * <p>
 * 目标：
 * <ul>
 *   <li>将 BizException 转换为稳定的 ErrorCode 与 message。</li>
 *   <li>兜底处理运行时异常，返回 SYSTEM_ERROR 并记录日志，避免泄露内部实现细节。</li>
 * </ul>
 */


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    /**
     * handleBiz：处理 common 模块的接口请求。
     */


    @ExceptionHandler(BizException.class)
    public ApiResponse<Void> handleBiz(BizException ex) {
        return ApiResponse.fail(ex.getErrorCode(), ex.getMessage());
    }
    /**
     * handleValid：处理 common 模块的接口请求。
     */


    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<Void> handleValid(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(this::fmtFieldError)
                .collect(Collectors.joining("; "));
        return ApiResponse.fail(ErrorCode.PARAM_ERROR, msg);
    }
    /**
     * handleConstraint：处理 common 模块的接口请求。
     */


    @ExceptionHandler(ConstraintViolationException.class)
    public ApiResponse<Void> handleConstraint(ConstraintViolationException ex) {
        return ApiResponse.fail(ErrorCode.PARAM_ERROR, ex.getMessage());
    }
    /**
     * handleBadJson：处理 common 模块的接口请求。
     */


    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<Void> handleBadJson(HttpMessageNotReadableException ex) {
        return ApiResponse.fail(ErrorCode.PARAM_ERROR, "请求体 JSON 不可解析");
    }
    /**
     * handleOther：处理 common 模块的接口请求。
     */


    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleOther(Exception ex) {
        log.error("Unhandled exception", ex);
        return ApiResponse.fail(ErrorCode.SYSTEM_ERROR);
    }

    private String fmtFieldError(FieldError e) {
        return e.getField() + ": " + (e.getDefaultMessage() == null ? "invalid" : e.getDefaultMessage());
    }
}
