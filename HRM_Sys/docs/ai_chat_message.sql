-- AI 助手会话表
-- 一个 session_id = 前端一段对话；换会话就换 session_id，历史互不串
CREATE TABLE IF NOT EXISTS `ai_chat_message` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT       NOT NULL COMMENT '所属用户 id',
  `session_id`  VARCHAR(64)  NOT NULL COMMENT '会话标识，前端生成（打开一次新对话 = 一个新 session）',
  `role`        VARCHAR(16)  NOT NULL COMMENT 'user=员工提问，assistant=助手回答',
  `content`     TEXT         NOT NULL COMMENT '消息正文（已剥离 [[ACTION:...]] 动作指令）',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_session` (`user_id`, `session_id`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 助手会话消息';
