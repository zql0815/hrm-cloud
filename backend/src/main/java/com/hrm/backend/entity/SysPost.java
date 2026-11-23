package com.hrm.backend.entity;

import lombok.Data;
import java.util.Date;

@Data
public class SysPost {
    private Long id; // 岗位ID
    private String postName; // 岗位名称
    private String description; // 岗位描述
    private Date createTime; // 创建时间
    private Date updateTime; // 更新时间
    private Integer isDeleted; // 是否删除（0：未删除，1：已删除）
}
