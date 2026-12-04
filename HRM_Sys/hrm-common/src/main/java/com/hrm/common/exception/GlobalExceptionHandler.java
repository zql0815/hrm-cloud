package com.hrm.common.exception;

import com.hrm.common.dto.ResponseResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseResult handleException(Exception ex) {
        ex.printStackTrace();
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
        return ResponseResult.failure(codeEnum.getCode(), codeEnum.getMsg());
    }
}