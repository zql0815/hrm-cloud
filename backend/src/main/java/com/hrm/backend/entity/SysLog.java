package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysLog {
    private Integer id;//日志id
    private Integer userId;//操作用户id
    private String username;//操作用户名
    private String operation;//操作描述
    private String requestUrl;//请求地址
    private String requestMethod;//请求方式
    private String requestParam;//请求参数
    private String ip;//操作ip地址
    private Integer status;//操作状态（1成功，0失败）
    private String errorMsg;//错误信息
    private Integer costTime;//耗时（毫秒）
    private LocalDateTime createTime;//创建时间
}
