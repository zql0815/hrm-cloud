package com.hrm.common.exception;

import lombok.Getter;

@Getter
public enum ErrorCodeEnum {
    SUCCESS("200", "操作成功"),
    TOKEN_IS_ERROR("301", "令牌被篡改"),
    TOKEN_EXPIRED("302", "令牌已过期"),
    TOKEN_IS_EMPTY("303", "令牌为空"),
    USER_NOT_FOUND("401", "用户不存在"),
    PASSWORD_ERROR("402", "用户名或密码错误"),
    USER_DISABLED("403", "账号已停用"),
    ROLE_DENIED("404", "当前账号无权登录该系统"),
    FAIL("500", "操作失败"),
    DATA_NOT_EXIST("501", "部门不存在"),
    DEPT_NAME_EXIST("502", "部门名称已存在"),
    DEPT_PHONE_EXIST("503", "联系电话已存在"),
    PARAM_ERROR("400", "参数错误"),
    DEPT_HAS_CHILD("504", "该部门下还有子部门，无法删除"),
    DEPT_HAS_USER("505", "该部门下还有用户，无法删除"),
    ROLE_NOT_FOUND("506", "角色不存在"),
    ROLE_KEY_EXISTS("507", "角色标识已存在"),
    ROLE_HAS_USER("508", "该角色下还有用户，无法删除"),
    MENU_NOT_FOUND("509", "菜单不存在"),
    MENU_NAME_EXIST("510", "同级菜单名称已存在"),
    MENU_HAS_CHILD("511", "该菜单下还有子菜单，无法删除"),

    USERNAME_ALREADY_EXISTS("501", "用户名已存在"),

    POST_NOT_FOUND("512", "岗位不存在"),
    POST_CODE_EXISTS("513", "岗位编码已存在"),
    POST_NAME_EXISTS_IN_DEPT("514", "该部门下已存在同名岗位"),
    POST_HAS_USER("515", "岗位已有员工，无法删除"),

    FILE_NOT_FOUND("516", "文件不存在"),

    SCHEDULE_NOT_FOUND("517", "排班模板不存在"),
    SCHEDULE_NAME_EXISTS("518", "排班模板名称已存在"),
    SCHEDULE_IN_USE("519", "该排班模板已被员工使用，无法删除"),

    USER_SCHEDULE_CONFLICT("520", "排班时间区间冲突"),
    USER_SCHEDULE_NOT_FOUND("521", "员工排班记录不存在");

    private String code;
    private String msg;

    ErrorCodeEnum(String code, String msg){
        this.code = code;
        this.msg = msg;
    }
}