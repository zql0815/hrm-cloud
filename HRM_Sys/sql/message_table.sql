-- ============================================================
-- HRM 消息中心建表脚本
-- 数据库: hr_manage
-- 执行完重启 hrm-client 和 hrm-admin 即可
-- ============================================================

USE hr_manage;

CREATE TABLE IF NOT EXISTS sys_message (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    receiver_id   BIGINT       NOT NULL COMMENT '接收人 userId',
    sender_id     BIGINT                COMMENT '发送人 userId（审批人）',
    title         VARCHAR(128) NOT NULL COMMENT '消息标题',
    content       TEXT                  COMMENT '消息内容',
    msg_type      VARCHAR(32)  DEFAULT 'SYSTEM' COMMENT 'APPROVE/REJECT/SYSTEM/REMIND',
    biz_type      VARCHAR(32)           COMMENT 'OVERTIME/TRIP/LEAVE/CLOCK_REPAIR',
    biz_id        BIGINT                COMMENT '业务单据 id',
    is_read       TINYINT(1)   DEFAULT 0 COMMENT '0未读 1已读',
    create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_receiver_read (receiver_id, is_read),
    INDEX idx_create_time   (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息表';

-- 可选：插一条测试数据验证
-- INSERT INTO sys_message (receiver_id, sender_id, title, content, msg_type, biz_type, biz_id, is_read)
-- VALUES (1, 1, '测试消息', '这是一条测试消息，如果能看到说明消息中心正常了', 'SYSTEM', NULL, NULL, 0);