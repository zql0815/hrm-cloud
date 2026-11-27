package com.hrm.common.dto;

import lombok.Data;

@Data
public class SysUserQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String username;
    private String realName;
    private String phone;
    private Integer status;
    private String empNo;
    private Long deptId;
    private String hireDateStart;
    private String hireDateEnd;
}