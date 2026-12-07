package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysMessage {
    private Long id;
    private Long receiverId;
    private Long senderId;
    private String title;
    private String content;
    private String msgType;
    private String bizType;
    private Long bizId;
    private Boolean isRead;
    private LocalDateTime createTime;
}