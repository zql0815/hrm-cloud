package com.hrm.backend.entity;

import lombok.Data;
import java.util.Date;

@Data
public class ApprovalFlowRecord {
    private Long id;            // 主键ID
    private String applyType;   // 申请类型（LEAVE/OVER）
    private Long applyId;       // 申请单ID（对应各申请表）
    private Long nodeId;        // 流程节点ID
    private Integer sort;       // 节点序号
    private Long auditorId;     // 操作人ID
    private String action;      // 操作：PASS(通过)/REJECT
    private String remark;      // 备注（如驳回原因、转办说明）
    private String afterStatus; // 操作后申请单状态
    private Long transferTo;    // 转办目标人ID
    private Date auditTime;     // 操作时间
}
