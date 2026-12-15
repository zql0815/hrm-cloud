-- AI 长期记忆：用户说过"以后叫我牛大哥""我习惯…"这类偏好，存这里，每次问答都带上
CREATE TABLE IF NOT EXISTS ai_user_memory (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL COMMENT '归属用户',
    content     VARCHAR(255) NOT NULL COMMENT '一句话记忆，如：叫我牛大哥',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='AI 长期记忆';