package com.hrm.backend.exception;

import com.hrm.backend.dto.ResponseResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


//全局异常拦截注解，用于拦截所有异常
@RestControllerAdvice
public class GlobalExceptionHandler {
    //全局异常拦截注解，用于拦截所有异常
    @ExceptionHandler(Exception.class)
    public ResponseResult handleException(Exception ex){
        //根据异常类型返回对应的ResponseResult
        return ResponseResult.failure(ErrorCodeEnum.FAIL.getCode(), ex.getMessage());
    }

    //全局异常拦截注解，用于拦截MethodArgumentNotValidException异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseResult handleException(MethodArgumentNotValidException ex){
        return ResponseResult.failure(ErrorCodeEnum.FAIL.getCode(),
                ex.getBindingResult().getFieldError().getDefaultMessage());
    }

    //全局异常拦截注解，用于拦截BusinessException异常
    @ExceptionHandler(BusinessException.class)
    public ResponseResult handleException(BusinessException ex){
        //从异常中获取ErrorCodeEnum
        ErrorCodeEnum codeEnum = ex.getErrorCodeEnum();
        //根据ErrorCodeEnum返回对应的ResponseResult
        return ResponseResult.failure(codeEnum.getCode(), codeEnum.getMsg());
    }
}