package com.hrm.common.entity;

import lombok.Data;
import java.util.Date;

@Data
public class SysPost {
    private Long id;
    private String postName;
    private String postCode;
    private Long deptId;
    private Integer sort;
    private Integer status;
    private String description;
    private String remark;
    private Date createTime;
    private Date updateTime;
    private Integer isDeleted;

    private String deptName;
}