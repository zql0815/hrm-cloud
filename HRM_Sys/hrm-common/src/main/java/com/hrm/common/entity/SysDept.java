package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class SysDept {
    private Long id;
    private Long parentId;
    private String deptName;
    private Long leaderId;
    private String phone;
    private Integer sort;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer isDeleted;
    private List<SysDept> children;
}