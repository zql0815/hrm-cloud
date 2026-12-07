package com.hrm.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class LeaveApply {
    private Integer id;
    private Integer userId;
    private String title;
    private String leaveType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private BigDecimal totalDay;
    private String reason;
    private String medicalCertUrl;
    private Integer templateId;
    private Integer currentNodeId;
    private Integer currentAuditorId;
    private Integer auditLevel;
    private String auditStatus;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer isDeleted;
}