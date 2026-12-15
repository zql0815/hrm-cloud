package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 助手的一条会话消息。
 * role=user 是员工问的，role=assistant 是助手答的；
 * 同一个 sessionId 的消息按 id 从小到大就是一段完整对话。
 */
@Data
public class AiChatMessage {
    private Long id;
    private Long userId;
    private String sessionId;
    private String role;
    private String content;
    private LocalDateTime createTime;
}
