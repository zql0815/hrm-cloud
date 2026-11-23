package com.hrm.backend.entity;

import lombok.Data;
import java.util.Date;

@Data
public class SysDept {
    private Long id;            // 部门ID
    private Long parentId;      // 父部门ID
    private String deptName;    // 部门名称
    private Long leaderId;      // 负责人ID
    private String phone;       // 联系电话
    private Integer sort;       // 排序号
    private Date createTime;    // 创建时间
    private Date updateTime;    // 更新时间
    private Integer isDeleted;  // 是否删除（0：未删除，1：已删除）
}
