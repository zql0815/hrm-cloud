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
    DATA_NOT_EXIST("501", "部门不存在"),
    DEPT_NAME_EXIST("502", "部门名称已存在"),
    DEPT_PHONE_EXIST("503", "联系电话已存在"),
    PARAM_ERROR("400", "参数错误"),
    DEPT_HAS_CHILD("504", "该部门下还有子部门，无法删除"),
    DEPT_HAS_USER("505", "该部门下还有用户，无法删除"),

    ;
    private String code; //错误码
    private String msg; //错误信息

    ErrorCodeEnum(String code, String msg){
        this.code = code;
        this.msg = msg;
    }
}