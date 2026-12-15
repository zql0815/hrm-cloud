package com.hrm.common.dto;

import lombok.Data;

import java.util.List;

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

    // 以下两个由后台按当前登录账号自动填，前端传了也会被覆盖
    private Integer excludeUserId;      // 不显示自己
    private List<String> hideRoleKeys;  // 不显示哪些角色的账号（等级不低于自己的）
}