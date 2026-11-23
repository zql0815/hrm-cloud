package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysDept {
    private Integer id;//部门id
    private Integer parentId;// 父部门id
    private String deptName;//部门名称
    private Integer leaderId;//负责人id
    private String phone;//联系电话
    private Integer sort;//排序号
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）
}
