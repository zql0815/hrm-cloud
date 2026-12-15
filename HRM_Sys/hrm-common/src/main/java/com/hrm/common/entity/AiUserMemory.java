package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** AI 长期记忆：一句"以后叫我牛大哥"这种偏好，重登/换会话都不丢 */
@Data
public class AiUserMemory {
    private Long id;
    private Long userId;
    private String content;
    private LocalDateTime createTime;
}