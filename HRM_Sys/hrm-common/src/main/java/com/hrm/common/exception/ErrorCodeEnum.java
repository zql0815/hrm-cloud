package com.hrm.common.exception;

import lombok.Getter;

@Getter
public enum ErrorCodeEnum {
    SUCCESS("200", "操作成功"),
    TOKEN_IS_ERROR("301", "令牌被篡改"),
    TOKEN_EXPIRED("302", "令牌已过期"),
    TOKEN_IS_EMPTY("303", "令牌为空"),
    USER_NOT_FOUND("401", "用户不存在"),
    PASSWORD_ERROR("402", "密码错误"),
    USER_DISABLED("403", "账号已停用"),
    ROLE_DENIED("404", "当前账号无权登录该系统"),
    USERNAME_ALREADY_EXISTS("405", "用户名已存在"),
    FAIL("500", "操作失败"),
    ;
    private String code; //错误码
    private String msg; //错误信息

    ErrorCodeEnum(String code, String msg){
        this.code = code;
        this.msg = msg;
    }
}