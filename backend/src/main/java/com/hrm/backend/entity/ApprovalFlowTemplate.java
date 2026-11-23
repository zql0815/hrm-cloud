package com.hrm.backend.entity;

import lombok.Data;
import java.util.Date;

@Data
public class ApprovalFlowTemplate {
    private Long id;            // 主键ID
    private String templateKey; // 模板标识（LEAVE等）
    private String templateName;// 模板名称（如请假）
    private String description; // 模板描述
    private Integer status;      // 状态：0停用 1启用
    private Date createTime;    // 创建时间
    private Date updateTime;    // 更新时间
    private Integer isDeleted;  // 是否删除（0：未删除，1：已删除）
}
