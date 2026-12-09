package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
//公告表
public class SysNotice {
    private Long id;
    //'公告标题'
    private String title;
    //'公告内容'
    private String content;
    //'公告类型'
    private String noticeType;
    //'发布状态'
    private Integer publishStatus;
    //'发布时间'
    private LocalDateTime publishTime;
    //'创建人'
    private Long createBy;
    private String createByName;
    private LocalDateTime createTime;
    //'更新时间'
    private LocalDateTime updateBy;
    //'更新人'
    private Integer isDeleted;
}