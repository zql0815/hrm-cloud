package com.hrm.common.config;

/**
 * 全局常量：JWT 载荷中的 key 统一从这里取，避免两边写错
 */
public class GlobalConstant {

    public static final String CURRENT_USER = "userInfo";
    public static final String USER_ID = "userId";
    public static final String USERNAME = "username";
    public static final String ROLES = "roles";
    public static final String PERMISSIONS = "permissions";

    public static final String CLIENT_TYPE_ADMIN = "admin";
    public static final String CLIENT_TYPE_CLIENT = "client";

    public static final String ROLE_KEY_ADMIN = "admin";
    public static final String ROLE_KEY_HR = "hr";
    public static final String ROLE_KEY_LEADER = "leader";
    public static final String ROLE_KEY_EMP = "emp";


    private GlobalConstant() {
    }
}