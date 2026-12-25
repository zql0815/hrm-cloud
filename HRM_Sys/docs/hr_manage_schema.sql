
/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `ai_chat_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_chat_message` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '所属用户 id',
  `session_id` varchar(64) NOT NULL COMMENT '会话标识，前端生成（打开一次新对话 = 一个新 session）',
  `role` varchar(16) NOT NULL COMMENT 'user=员工提问，assistant=助手回答',
  `content` text NOT NULL COMMENT '消息正文（已剥离 [[ACTION:...]] 动作指令）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_session` (`user_id`,`session_id`,`id`)
) ENGINE=InnoDB AUTO_INCREMENT=514 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 助手会话消息';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `ai_user_memory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ai_user_memory` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `content` varchar(255) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `approval_flow_node`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `approval_flow_node` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `template_id` bigint NOT NULL COMMENT '所属模板ID（approval_flow_template.id）',
  `node_name` varchar(100) NOT NULL COMMENT '节点名称（如"部门主管审批"）',
  `sort` int NOT NULL COMMENT '节点顺序（1、2、3）',
  `auditor_type` varchar(20) NOT NULL COMMENT '审批人类型：ROLE（指定角色）/DEPT_LEADER（部门负责人）/SPEC（指定人）',
  `auditor_ref` varchar(50) DEFAULT NULL COMMENT '审批人引用：ROLE时存role_key，SPEC时存user_id',
  `sign_type` varchar(20) DEFAULT 'OR' COMMENT '签批类型：OR（或签，任意一人通过即可）/AND（会签，所有人通过才行）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_template_id` (`template_id`),
  KEY `idx_sort` (`sort`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批流程节点表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `approval_flow_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `approval_flow_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `apply_type` varchar(30) NOT NULL COMMENT '申请类型（LEAVE/OVERTIME/TRIP/RESIGN/CLOCK_REPAIR）',
  `apply_id` bigint NOT NULL COMMENT '申请单ID（对应各申请表的id）',
  `node_id` bigint DEFAULT NULL COMMENT '流程节点ID（approval_flow_node.id）',
  `sort` int DEFAULT NULL COMMENT '节点序号（对应node.sort）',
  `auditor_id` bigint NOT NULL COMMENT '操作人ID（sys_user.id）',
  `action` varchar(20) NOT NULL COMMENT '操作：PASS（通过）/REJECT（驳回）/TRANSFER（转办）/WITHDRAW（撤回）',
  `remark` text COMMENT '备注（如驳回原因、转办说明）',
  `after_status` varchar(20) DEFAULT NULL COMMENT '操作后申请单状态（PENDING/PASS/REJECT/CANCEL/REEDIT/TRANSFER）',
  `transfer_to` bigint DEFAULT NULL COMMENT '转办目标人ID（sys_user.id，仅TRANSFER时有值）',
  `audit_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_apply` (`apply_type`,`apply_id`),
  KEY `idx_auditor_id` (`auditor_id`),
  KEY `idx_node_id` (`node_id`)
) ENGINE=InnoDB AUTO_INCREMENT=86 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批流转记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `approval_flow_template`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `approval_flow_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `template_key` varchar(50) NOT NULL COMMENT '模板标识（LEAVE/OVERTIME/TRIP/RESIGN/CLOCK_REPAIR）',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称（如"请假审批流程"）',
  `description` varchar(255) DEFAULT NULL COMMENT '模板描述',
  `status` tinyint DEFAULT '1' COMMENT '状态：0停用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `template_key` (`template_key`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='审批流程模板表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `attendance`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `attendance` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID（sys_user.id）',
  `clock_date` date NOT NULL COMMENT '考勤日期',
  `schedule_id` bigint DEFAULT NULL COMMENT '关联排班ID（sys_schedule.id）',
  `leave_apply_id` bigint DEFAULT NULL COMMENT '关联请假单ID（leave_apply.id）',
  `overtime_apply_id` bigint DEFAULT NULL COMMENT '关联加班单ID（overtime_apply.id）',
  `trip_apply_id` bigint DEFAULT NULL COMMENT '关联出差单ID（business_trip_apply.id）',
  `late_minutes` int DEFAULT '0' COMMENT '迟到分钟数',
  `early_minutes` int DEFAULT '0' COMMENT '早退分钟数',
  `work_hours` decimal(4,1) DEFAULT '0.0' COMMENT '实际工作小时数（扣除午休）',
  `status` varchar(20) NOT NULL COMMENT '考勤状态（正常/迟到/早退/缺卡/请假/出差/加班）',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注（如"请假：年假1天"）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`,`clock_date`) COMMENT '同一用户同一天只能有一条考勤汇总',
  KEY `idx_clock_date` (`clock_date`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=385 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='当天考勤汇总表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `attendance_clock_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `attendance_clock_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `attendance_id` bigint NOT NULL COMMENT '关联考勤汇总ID（attendance.id）',
  `user_id` bigint NOT NULL COMMENT '用户ID（冗余，方便查询）',
  `clock_time` datetime NOT NULL COMMENT '打卡时间',
  `clock_type` varchar(20) NOT NULL COMMENT '打卡类型：IN（上班）/OUT（下班）/TEMP（临时外出）',
  `location` varchar(255) DEFAULT NULL COMMENT '打卡定位（可选参数，前端可不传）',
  `source` varchar(20) DEFAULT NULL COMMENT '打卡来源：PC/H5/考勤机/APP（可选）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_attendance_id` (`attendance_id`),
  KEY `idx_user_clock_time` (`user_id`,`clock_time`)
) ENGINE=InnoDB AUTO_INCREMENT=608 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='打卡明细日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `business_trip_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `business_trip_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `title` varchar(100) DEFAULT NULL COMMENT '申请标题',
  `destination` varchar(100) NOT NULL COMMENT '出差目的地',
  `transport_type` varchar(30) DEFAULT NULL COMMENT '交通方式（飞机/高铁/汽车）',
  `start_time` datetime NOT NULL COMMENT '出差开始时间',
  `end_time` datetime NOT NULL COMMENT '出差结束时间',
  `total_day` decimal(3,1) NOT NULL COMMENT '出差总天数',
  `reason` text COMMENT '出差事由',
  `hotel_fee` decimal(10,2) DEFAULT NULL COMMENT '预估住宿费',
  `transport_fee` decimal(10,2) DEFAULT NULL COMMENT '预估交通费',
  `total_fee` decimal(10,2) DEFAULT NULL COMMENT '预估总费用',
  `template_id` bigint DEFAULT NULL COMMENT '关联流程模板ID',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前待审批节点ID',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前待审批人ID',
  `audit_level` int DEFAULT '1' COMMENT '当前走到第几级节点',
  `audit_status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  `archive_status` tinyint DEFAULT '0' COMMENT '归档状态 0未归档 1已归档',
  `reimburse_status` varchar(32) DEFAULT '未提交' COMMENT '报销状态',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_current_auditor` (`current_auditor_id`,`audit_status`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=27 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='出差申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `business_trip_reimburse`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `business_trip_reimburse` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `trip_apply_id` bigint NOT NULL COMMENT '关联出差申请ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `actual_hotel_fee` decimal(12,2) DEFAULT '0.00' COMMENT '实际住宿费',
  `actual_transport_fee` decimal(12,2) DEFAULT '0.00' COMMENT '实际交通费',
  `actual_meal_fee` decimal(12,2) DEFAULT '0.00' COMMENT '实际餐饮费',
  `actual_other_fee` decimal(12,2) DEFAULT '0.00' COMMENT '实际其他费用',
  `actual_total_fee` decimal(12,2) DEFAULT '0.00' COMMENT '实际总费用',
  `invoice_urls` text COMMENT '发票URL',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注说明',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前审批人',
  `audit_level` int DEFAULT '1' COMMENT '审批级别',
  `audit_status` varchar(16) DEFAULT 'PENDING' COMMENT '审批状态',
  `audit_remark` varchar(500) DEFAULT NULL COMMENT '审批意见',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_trip_apply` (`trip_apply_id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='出差报销表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `clock_repair_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `clock_repair_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `title` varchar(100) DEFAULT NULL COMMENT '申请标题',
  `target_clock_time` datetime NOT NULL COMMENT '需要补打的时间（如2024-05-20 09:00:00）',
  `clock_type` varchar(20) NOT NULL COMMENT '补卡类型：IN（上班）/OUT（下班）',
  `reason` text NOT NULL COMMENT '补卡原因',
  `template_id` bigint DEFAULT NULL COMMENT '关联流程模板ID',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前待审批节点ID',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前待审批人ID',
  `audit_level` int DEFAULT '1' COMMENT '当前走到第几级节点',
  `audit_status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_current_auditor` (`current_auditor_id`,`audit_status`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='补卡申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `leave_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `leave_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID（sys_user.id）',
  `title` varchar(100) DEFAULT NULL COMMENT '申请标题（如"年假申请-张XX"）',
  `leave_type` varchar(30) NOT NULL COMMENT '请假类型（事假/病假/年假/婚假/产假/丧假）',
  `start_time` datetime NOT NULL COMMENT '请假开始时间',
  `end_time` datetime NOT NULL COMMENT '请假结束时间',
  `total_day` decimal(3,1) NOT NULL COMMENT '请假总工作日（系统根据工作日历自动计算，排除周末节假日）',
  `reason` text COMMENT '请假原因',
  `medical_cert_url` longtext COMMENT '医院诊断证明图片（base64 dataURL）',
  `template_id` bigint DEFAULT NULL COMMENT '关联流程模板ID（approval_flow_template.id）',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前待审批节点ID（approval_flow_node.id）',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前待审批人ID（sys_user.id）',
  `audit_level` int DEFAULT '1' COMMENT '当前走到第几级节点',
  `audit_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '审批状态：PENDING/PASS/REJECT/CANCEL/REEDIT/TRANSFER',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_current_auditor` (`current_auditor_id`,`audit_status`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='请假申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `overtime_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `overtime_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `title` varchar(100) DEFAULT NULL COMMENT '申请标题（如"周末加班-项目上线"）',
  `start_time` datetime NOT NULL COMMENT '加班开始时间',
  `end_time` datetime NOT NULL COMMENT '加班结束时间',
  `overtime_hours` decimal(4,1) NOT NULL COMMENT '加班时长（小时）',
  `overtime_location` varchar(100) DEFAULT NULL COMMENT '加班地点',
  `reason` text COMMENT '加班原因',
  `template_id` bigint DEFAULT NULL COMMENT '关联流程模板ID',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前待审批节点ID',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前待审批人ID',
  `audit_level` int DEFAULT '1' COMMENT '当前走到第几级节点',
  `audit_status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_current_auditor` (`current_auditor_id`,`audit_status`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=23 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='加班申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `regular_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `regular_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `title` varchar(100) DEFAULT NULL COMMENT '申请标题',
  `expect_date` date NOT NULL COMMENT '拟转正日期',
  `self_review` text COMMENT '试用期述职/表现说明',
  `template_id` bigint DEFAULT NULL COMMENT '关联流程模板ID',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前待审批节点ID',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前待审批人ID',
  `audit_level` int DEFAULT '1' COMMENT '当前走到第几级节点',
  `audit_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT '审批状态',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_current_auditor` (`current_auditor_id`,`audit_status`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='转正申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `resignation_apply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `resignation_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '申请人ID',
  `title` varchar(100) DEFAULT NULL COMMENT '申请标题（如"离职申请-张三"）',
  `resign_type` varchar(30) NOT NULL COMMENT '离职类型（主动/被动/合同到期）',
  `apply_date` date NOT NULL COMMENT '申请离职日期',
  `expect_leave_date` date DEFAULT NULL COMMENT '期望离职日期',
  `handover_person_id` bigint DEFAULT NULL COMMENT '工作交接人ID（sys_user.id）',
  `reason` text COMMENT '离职原因',
  `template_id` bigint DEFAULT NULL COMMENT '关联流程模板ID',
  `current_node_id` bigint DEFAULT NULL COMMENT '当前待审批节点ID',
  `current_auditor_id` bigint DEFAULT NULL COMMENT '当前待审批人ID',
  `audit_level` int DEFAULT '1' COMMENT '当前走到第几级节点',
  `audit_status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_current_auditor` (`current_auditor_id`,`audit_status`),
  KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='离职申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dept` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `parent_id` bigint DEFAULT '0' COMMENT '父部门ID（0为顶级）',
  `dept_name` varchar(50) NOT NULL COMMENT '部门名称',
  `leader_id` bigint DEFAULT NULL COMMENT '部门负责人ID（sys_user.id）',
  `phone` varchar(30) DEFAULT NULL COMMENT '部门联系电话',
  `sort` int DEFAULT '0' COMMENT '排序',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_leader_id` (`leader_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `file_name` varchar(200) DEFAULT NULL COMMENT '原始文件名',
  `file_url` varchar(255) NOT NULL COMMENT '存储URL（本地/OSS/MinIO，预留切换）',
  `file_size` bigint DEFAULT NULL COMMENT '文件大小（字节）',
  `file_type` varchar(20) DEFAULT NULL COMMENT '文件类型（pdf/docx等）',
  `upload_user_id` bigint DEFAULT NULL COMMENT '上传人ID（sys_user.id）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_upload_user` (`upload_user_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint DEFAULT NULL COMMENT '操作人ID（sys_user.id）',
  `username` varchar(50) DEFAULT NULL COMMENT '操作人账号（冗余，方便查询）',
  `operation` varchar(100) DEFAULT NULL COMMENT '操作描述（如"新增员工"）',
  `request_url` varchar(255) DEFAULT NULL COMMENT '请求URL',
  `request_method` varchar(10) DEFAULT NULL COMMENT '请求方式（GET/POST等）',
  `request_param` text COMMENT '请求参数（脱敏）',
  `ip` varchar(50) DEFAULT NULL COMMENT 'IP地址',
  `status` tinyint DEFAULT NULL COMMENT '操作状态：0失败 1成功',
  `error_msg` text COMMENT '失败原因',
  `cost_time` bigint DEFAULT NULL COMMENT '耗时（毫秒）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=1559 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID（0为顶级）',
  `menu_name` varchar(100) NOT NULL COMMENT '菜单/权限名称',
  `menu_type` tinyint NOT NULL COMMENT '类型：0目录 1菜单 2按钮权限',
  `path` varchar(255) DEFAULT NULL COMMENT '前端路由路径（菜单用）',
  `component` varchar(255) DEFAULT NULL COMMENT '前端组件路径（菜单用）',
  `perms` varchar(100) DEFAULT NULL COMMENT '权限标识（按钮用，如approval:submit）',
  `icon` varchar(50) DEFAULT NULL COMMENT '菜单图标',
  `sort` int DEFAULT '0' COMMENT '排序',
  `visible` tinyint DEFAULT '1' COMMENT '是否可见：0隐藏 1显示',
  `status` tinyint DEFAULT '1' COMMENT '状态：0停用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_perms` (`perms`)
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜单/权限表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_message` (
  `id` int NOT NULL AUTO_INCREMENT,
  `receiver_id` bigint NOT NULL COMMENT '接收人 userId',
  `sender_id` bigint DEFAULT NULL COMMENT '发送人 userId（审批人）',
  `title` varchar(128) NOT NULL COMMENT '消息标题',
  `content` text COMMENT '消息内容',
  `msg_type` varchar(32) DEFAULT 'SYSTEM' COMMENT 'APPROVE/REJECT/SYSTEM/REMIND',
  `biz_type` varchar(32) DEFAULT NULL COMMENT 'OVERTIME/TRIP/LEAVE/CLOCK_REPAIR',
  `biz_id` bigint DEFAULT NULL COMMENT '业务单据 id',
  `is_read` tinyint(1) DEFAULT '0' COMMENT '0未读 1已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_receiver_read` (`receiver_id`,`is_read`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=1042 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内消息表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_notice`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_notice` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `title` varchar(100) NOT NULL COMMENT '公告标题',
  `content` text COMMENT '公告内容',
  `notice_type` varchar(30) DEFAULT NULL COMMENT '公告类型（通知/制度/公告）',
  `publish_status` tinyint DEFAULT '0' COMMENT '发布状态：0草稿 1发布',
  `publish_time` datetime DEFAULT NULL COMMENT '定时发布时间（P2扩展，可选）',
  `create_by` bigint DEFAULT NULL COMMENT '创建人ID（sys_user.id）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_publish_status` (`publish_status`),
  KEY `idx_create_by` (`create_by`)
) ENGINE=InnoDB AUTO_INCREMENT=83 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_post`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_post` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `post_name` varchar(50) NOT NULL COMMENT '岗位名称',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门id',
  `description` varchar(255) DEFAULT NULL COMMENT '岗位描述',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  `post_code` varchar(64) DEFAULT NULL COMMENT '岗位编码',
  `sort` int DEFAULT '0' COMMENT '排序号',
  `status` tinyint DEFAULT '1' COMMENT '0禁用 1启用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept_post` (`dept_id`,`post_name`,`is_deleted`),
  UNIQUE KEY `uk_post_code` (`post_code`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='岗位表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_key` varchar(50) NOT NULL COMMENT '角色标识（如ADMIN/HR/LEADER/EMP）',
  `role_name` varchar(100) NOT NULL COMMENT '角色名称',
  `description` varchar(255) DEFAULT NULL COMMENT '角色描述',
  `sort` int DEFAULT '0' COMMENT '排序',
  `status` tinyint DEFAULT '1' COMMENT '状态：0停用 1启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `role_key` (`role_key`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `role_id` bigint NOT NULL COMMENT '角色ID（sys_role.id）',
  `menu_id` bigint NOT NULL COMMENT '菜单/权限ID（sys_menu.id）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`,`menu_id`) COMMENT '同一角色同一菜单唯一',
  KEY `idx_role_id` (`role_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB AUTO_INCREMENT=69 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色-菜单中间表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `schedule_name` varchar(100) NOT NULL COMMENT '排班名称（如"标准朝九晚六"）',
  `start_time` time NOT NULL COMMENT '上班时间（如09:00:00）',
  `end_time` time NOT NULL COMMENT '下班时间（如18:00:00）',
  `lunch_start` time DEFAULT NULL COMMENT '午休开始时间',
  `lunch_end` time DEFAULT NULL COMMENT '午休结束时间',
  `late_tolerance` int DEFAULT '10' COMMENT '迟到宽容分钟（超过才算迟到）',
  `early_tolerance` int DEFAULT '10' COMMENT '早退宽容分钟（超过才算早退）',
  `clock_in_deadline` time DEFAULT NULL,
  `clock_out_deadline` time DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  `need_clock` tinyint DEFAULT '1',
  `clock_times` int DEFAULT '2',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='排班表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(50) DEFAULT NULL,
  `password` varchar(100) DEFAULT NULL,
  `emp_no` varchar(30) DEFAULT NULL COMMENT '工号',
  `real_name` varchar(50) NOT NULL COMMENT '真实姓名',
  `sex` tinyint DEFAULT '2' COMMENT '性别：0女 1男 2未知',
  `id_card` varchar(20) DEFAULT NULL COMMENT '身份证号',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `emergency_contact` varchar(50) DEFAULT NULL COMMENT '紧急联系人（HR必填）',
  `emergency_phone` varchar(20) DEFAULT NULL COMMENT '紧急联系人电话',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门ID（sys_dept.id）',
  `post_id` bigint DEFAULT NULL COMMENT '岗位ID（sys_post.id）',
  `hire_date` date DEFAULT NULL COMMENT '入职日期',
  `formal_date` date DEFAULT NULL COMMENT '转正日期',
  `resign_date` date DEFAULT NULL COMMENT '实际离职日期',
  `avatar` longtext COMMENT '头像(Base64 DataURL)',
  `status` tinyint DEFAULT '1' COMMENT '账号状态：0禁用 1正常',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0' COMMENT '逻辑删除：0未删 1已删',
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  UNIQUE KEY `emp_no` (`emp_no`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_post_id` (`post_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_user_post` FOREIGN KEY (`post_id`) REFERENCES `sys_post` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表（员工）';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID（sys_user.id）',
  `role_id` bigint NOT NULL COMMENT '角色ID（sys_role.id）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`) COMMENT '同一用户同一角色唯一',
  KEY `idx_user_id` (`user_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户-角色中间表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_user_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID（sys_user.id）',
  `schedule_id` bigint NOT NULL COMMENT '排班ID（sys_schedule.id）',
  `effective_date` date NOT NULL COMMENT '生效日期',
  `expire_date` date DEFAULT NULL COMMENT '失效日期（为空表示长期有效）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `is_deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_date` (`user_id`,`effective_date`) COMMENT '同一用户同一天只能有一个生效排班',
  KEY `idx_schedule_id` (`schedule_id`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户排班分配表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_work_calendar`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_work_calendar` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `calendar_date` date NOT NULL COMMENT '日期',
  `calendar_month` varchar(7) GENERATED ALWAYS AS (date_format(`calendar_date`,_utf8mb4'%Y-%m')) STORED COMMENT '月份（冗余字段，方便按月查询）',
  `type` tinyint NOT NULL COMMENT '日期类型：0休息日（周末）/1工作日/2法定节假日/3调休工作日',
  `remark` varchar(100) DEFAULT NULL COMMENT '备注（如"春节"、"国庆调休上班"）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `dept_id` bigint NOT NULL DEFAULT '0' COMMENT '部门ID，0表示全局全员生效',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_date_dept` (`calendar_date`,`dept_id`),
  KEY `idx_calendar_month` (`calendar_month`),
  KEY `idx_type` (`type`),
  KEY `idx_dept` (`dept_id`)
) ENGINE=InnoDB AUTO_INCREMENT=110 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工作日历表';
/*!40101 SET character_set_client = @saved_cs_client */;
DROP TABLE IF EXISTS `sys_work_calendar_publish`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_work_calendar_publish` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `calendar_month` varchar(7) NOT NULL COMMENT '月份 yyyy-MM',
  `dept_id` bigint NOT NULL DEFAULT '0' COMMENT '0 表示全公司',
  `snapshot` mediumtext COMMENT '发布时刻的生效排班 JSON',
  `publish_by` varchar(64) DEFAULT NULL,
  `publish_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_month_dept` (`calendar_month`,`dept_id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工作日历发布快照';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

