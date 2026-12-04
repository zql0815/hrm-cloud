package com.hrm.common.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApprovalFlowRecord {
    private Long id;
    private String applyType;
    private Long applyId;
    private Long nodeId;
    private Integer sort;
    private Long auditorId;
    private String action;
    private String remark;
    private String afterStatus;
    private Long transferTo;
    private LocalDateTime auditTime;
}