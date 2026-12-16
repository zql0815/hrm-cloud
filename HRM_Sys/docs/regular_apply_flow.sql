-- 转正（试用期转正）审批流程：申请表 + 审批模板/节点
-- 关联流程：员工门户提交转正申请 -> 部门主管 -> HR 审批 -> 通过后落定转正日期并自动发布全员公告

CREATE TABLE IF NOT EXISTS regular_apply (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  user_id BIGINT NOT NULL COMMENT '申请人ID',
  title VARCHAR(100) DEFAULT NULL COMMENT '申请标题',
  expect_date DATE NOT NULL COMMENT '拟转正日期',
  self_review TEXT COMMENT '试用期述职/表现说明',
  template_id BIGINT DEFAULT NULL COMMENT '关联流程模板ID',
  current_node_id BIGINT DEFAULT NULL COMMENT '当前待审批节点ID',
  current_auditor_id BIGINT DEFAULT NULL COMMENT '当前待审批人ID',
  audit_level INT DEFAULT 1 COMMENT '当前走到第几级节点',
  audit_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审批状态',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  is_deleted TINYINT DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_user_id (user_id),
  KEY idx_current_auditor (current_auditor_id, audit_status),
  KEY idx_audit_status (audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转正申请表';

INSERT INTO approval_flow_template (template_key, template_name, description, status, create_time, update_time, is_deleted)
VALUES ('REGULAR', '转正申请', '员工试用期转正审批流程', 1, NOW(), NOW(), 0);

SET @tpl = LAST_INSERT_ID();
INSERT INTO approval_flow_node (template_id, node_name, sort, auditor_type, auditor_ref, sign_type, create_time, update_time, is_deleted)
VALUES (@tpl, '部门主管审批', 1, 'DEPT_LEADER', '', 'OR', NOW(), NOW(), 0),
       (@tpl, 'HR人事审批', 2, 'ROLE', 'HR', 'OR', NOW(), NOW(), 0);
