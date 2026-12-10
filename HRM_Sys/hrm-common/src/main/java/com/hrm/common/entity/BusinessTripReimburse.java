package com.hrm.common.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class BusinessTripReimburse {
    private Long id;
    private Long tripApplyId;
    private Long userId;
    private BigDecimal actualHotelFee;
    private BigDecimal actualTransportFee;
    private BigDecimal actualMealFee;
    private BigDecimal actualOtherFee;
    private BigDecimal actualTotalFee;
    private String invoiceUrls;
    private String remark;
    private Long currentAuditorId;
    private Integer auditLevel;
    private String auditStatus;
    private String auditRemark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    private Integer isDeleted;
}