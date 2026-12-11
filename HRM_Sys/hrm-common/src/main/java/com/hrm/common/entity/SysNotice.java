package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysNotice {
    private Long id;
    private String title;
    private String content;
    private String noticeType;
    private Integer publishStatus;
    private LocalDateTime publishTime;
    private Long createBy;
    private String createByName;
    private LocalDateTime createTime;
}