package com.hrm.backend.entity;

import lombok.Data;
import java.util.Date;

@Data
public class ApprovalFlowNode {
    private Long id;            // 主键ID
    private Long templateId;    // 所属模板ID
    private String nodeName;    // 节点名称（如"部门主管审批"）
    private Integer sort;       // 节点顺序（1、2、3）
    private String auditorType; // 审批人类型：ROLE(指定角色)/DEPT
    private String auditorRef;  // 审批人引用：ROLE时存role_key
    private String signType;    // 签批类型：OR(或签，任意一人通过即可)
    private Date createTime;    // 创建时间
    private Date updateTime;    // 更新时间
    private Integer isDeleted;  // 是否删除（0：未删除，1：已删除）
}
