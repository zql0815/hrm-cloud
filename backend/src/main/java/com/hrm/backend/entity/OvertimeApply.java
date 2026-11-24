package com.hrm.backend.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OvertimeApply {
    private Integer id;//主键ID
    private Integer userId;//申请人ID
    private String title;//申请标题
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;//加班开始时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;//加班结束时间
    private BigDecimal overtimeHours;//加班时长（小时）
    private String overtimeLocation;//加班地点
    private String reason;//加班原因
    private Integer templateId;//关联流程模板ID
    private Integer currentNodeId;//当前待审批节点ID
    private Integer currentAuditorId;//当前待审批人ID
    private Integer auditLevel;//当前走到第几级节点
    private String auditStatus;//审批状态
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）

}
