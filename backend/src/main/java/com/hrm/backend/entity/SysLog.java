package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
//系统操作日志表
public class SysLog {
    private Long id;
    //'操作人ID'
    private Long userId;
    //'操作人账号
    private String username;
    //'操作人'
    private String operation;
    //'操作URL'
    private String requestUrl;
    //'操作方法'
    private String requestMethod;
    //'操作参数'
    private String requestParam;
    //'操作IP'
    private String ip;
    //'操作状态'
    private Integer status;
    //'操作错误信息'
    private String errorMsg;
    //'操作耗时'
    private Long costTime;
    //'操作时间'
    private LocalDateTime createTime;
}
