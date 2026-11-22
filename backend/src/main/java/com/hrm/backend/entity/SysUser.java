package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
// 系统用户实体类
public class SysUser {
    private Integer id;
    private String username;
    private String password;
    private String empNo;
    private String realName;
    private Integer sex;
    private String idCard;
    private String phone;
    private String email;
    private String emergencyContact;
    private String emergencyPhone;
    private Long deptId;
    private Long postId;
    private LocalDate hireDate;
    private LocalDate formalDate;
    private LocalDate resignDate;
    private String avatar;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer isDeleted;
}
