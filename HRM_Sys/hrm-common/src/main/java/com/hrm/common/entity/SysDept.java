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
    private String leaderName;      // 负责人姓名（非数据库字段，JOIN 查询得出）
    private List<SysDept> children;
}