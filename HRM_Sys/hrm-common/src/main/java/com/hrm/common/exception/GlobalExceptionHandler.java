package com.hrm.common.exception;

import com.hrm.common.dto.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseResult handleException(Exception ex) {
        // 业务校验失败（比如不可打卡时段）只记一行，打整段堆栈会拖慢接口响应，也把控制台刷满
        log.warn("请求异常: {}", ex.getMessage());
        return ResponseResult.failure(ErrorCodeEnum.FAIL.getCode(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseResult handleException(MethodArgumentNotValidException ex) {
        return ResponseResult.failure(ErrorCodeEnum.FAIL.getCode(),
                ex.getBindingResult().getFieldError().getDefaultMessage());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseResult handleException(BusinessException ex) {
        ErrorCodeEnum codeEnum = ex.getErrorCodeEnum();
        String message = ex.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = codeEnum == null ? ErrorCodeEnum.FAIL.getMsg() : codeEnum.getMsg();
        }
        String code = codeEnum == null ? ErrorCodeEnum.FAIL.getCode() : codeEnum.getCode();
        return ResponseResult.failure(code, message);
    }
}