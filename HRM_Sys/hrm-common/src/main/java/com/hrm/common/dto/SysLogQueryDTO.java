package com.hrm.common.dto;

import lombok.Data;

@Data
public class SysLogQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String username;
    private String operation;
    private Integer status;
    private String ip;
    private String startTime;
    private String endTime;
}