package com.hrm.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class BusinessTripApply {
    private Long id;//主键ID
    private Long userId;//申请人ID
    private String title;//申请标题
    private String destination;//出差目的地
    private String transportType;//交通方式（飞机/高铁/汽车）
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;//出差开始时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;//出差结束时间
    private BigDecimal totalDay;//出差总天数
    private String reason;//出差事由
    private BigDecimal hotelFee;//预估住宿费
    private BigDecimal transportFee;//预估交通费
    private BigDecimal totalFee;//预估总费用
    private Long templateId;//关联流程模板ID
    private Long currentNodeId;//当前待审批节点ID
    private Long currentAuditorId;//当前待审批人ID
    private Integer auditLevel;//当前走到第几级节点
    private String auditStatus;//审批状态
    private Integer archiveStatus;//归档状态（0未归档，1已归档）
    private String reimburseStatus;//报销状态（未提交/审批中/已报销/已驳回）
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;//创建时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;//更新时间
    private Integer isDeleted;//是否删除（0未删除，1已删除）
}