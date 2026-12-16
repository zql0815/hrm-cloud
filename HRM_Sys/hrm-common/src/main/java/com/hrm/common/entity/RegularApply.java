package com.hrm.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class RegularApply {
    private Long id;//主键ID
    private Long userId;//申请人ID
    private String title;//申请标题（如"转正申请-张三"）
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expectDate;//拟转正日期
    private String selfReview;//试用期述职/表现说明
    private Long templateId;//关联流程模板ID
    private Long currentNodeId;//当前待审批节点ID
    private Long currentAuditorId;//当前待审批人ID
    private Integer auditLevel;//当前走到第几级节点
    private String auditStatus;//审批状态
    private LocalDateTime createTime;//创建时间
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）

}
