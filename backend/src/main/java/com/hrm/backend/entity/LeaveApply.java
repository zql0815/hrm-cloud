package com.hrm.backend.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
public class LeaveApply {
    private Integer id;
    private Integer applyUserId;
    private String title;
    private String leaveType;
    private Date startTime;
    private Date endTime;
    private BigDecimal workDay;
    private String leaveReason;
    private String medicalCertUrl;
    private Integer templateId;
    private Integer currentNodeId;
    private Integer auditorId;
    private Integer level;
    private String status;
    private Date applyTime;
    private Date auditTime;
    private Integer deleted;

}
