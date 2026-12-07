package com.hrm.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ResignationApply {
    private Long id;//主键ID
    private Long userId;//申请人ID
    private String title;//申请标题
    private String resignType;//离职类型（主动/被动/合同到期）
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate applyDate;//申请离职日期
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expectLeaveDate;//期望离职日期
    private Long handoverPersonId;//工作交接人ID
    private String reason;//离职原因
    private Long templateId;//关联流程模板ID
    private Long currentNodeId;//当前待审批节点ID
    private Long currentAuditorId;//当前待审批人ID
    private Integer auditLevel;//当前走到第几级节点
    private String auditStatus;//审批状态
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）

}
