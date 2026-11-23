package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
//角色表
public class SysRole {
    private Long id;
    private String roleKey;
    private String roleName;
    private String description;
    private Integer sort;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer isDeleted;
}
