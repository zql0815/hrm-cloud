package com.hrm.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ClockRepairApply {
    private Long id;//主键ID
    private Long userId;//申请人ID
    private String title;//申请标题
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime targetClockTime;//需要补打的时间
    private String clockType;//补卡类型: IN(上班)/OUT(下班)
    private String reason;//补卡原因
    private Long templateId;//关联流程模板ID
    private Long currentNodeId;//当前待审批节点ID
    private Long currentAuditorId;//当前待审批人ID
    private Integer auditLevel;//当前走到第几级节点
    private String auditStatus;//审批状态
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;//创建时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）

}