-- 和序 Hrmony 种子数据：角色/菜单/部门/岗位/班次/审批模板 + 管理员账号
-- 导入顺序：先 hr_manage_schema.sql 建表，再导入本文件
-- 默认登录：admin / admin123（管理端 8081）；员工账号走「人事建档 → 员工注册」流程开通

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

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` VALUES (1,'ADMIN','超级管理员','拥有系统全部权限',1,1,'2026-11-16 19:47:38','2026-11-26 20:10:58',0);
INSERT INTO `sys_role` VALUES (2,'HR','人事HR','人事管理权限',2,1,'2026-11-16 19:47:38','2026-11-16 19:47:38',0);
INSERT INTO `sys_role` VALUES (3,'LEADER','部门主管','部门审批权限',3,1,'2026-11-16 19:47:38','2026-11-16 19:47:38',0);
INSERT INTO `sys_role` VALUES (4,'EMP','普通员工','普通员工基础权限',4,1,'2026-11-16 19:47:38','2026-11-16 19:47:38',0);
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `sys_menu` WRITE;
/*!40000 ALTER TABLE `sys_menu` DISABLE KEYS */;
INSERT INTO `sys_menu` VALUES (1,0,'系统管理',1,'/system','Layout','','system',1,1,1,'2026-11-16 19:47:42','2026-11-26 08:28:53',0);
INSERT INTO `sys_menu` VALUES (2,1,'用户管理',2,'/system/user','system/user','system:user:list','user',1,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (3,1,'部门管理',2,'/system/dept','system/dept','system:dept:list','tree',2,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (4,0,'人事管理',1,'/emp','Layout',NULL,'people',2,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (5,4,'员工档案',2,'/emp/info','emp/info','emp:list','user-filled',1,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (6,0,'审批中心',1,'/approval','Layout',NULL,'document',3,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (7,6,'我的审批',2,'/approval/my','approval/my','approval:todo','ticket',1,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (8,0,'考勤管理',1,'/attendance','Layout',NULL,'clock',4,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (9,8,'打卡记录',2,'/attendance/clock','attendance/clock','attendance:all:query','timer',1,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (10,0,'公告通知',2,'/notice','notice',NULL,'message',5,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (11,1,'角色管理',2,'/system/role','system/role',NULL,'peoples',3,1,1,'2026-11-25 20:53:33','2026-11-25 20:53:33',0);
INSERT INTO `sys_menu` VALUES (13,1,'岗位管理',2,'/system/post','system/post','post:list','peoples',4,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (14,1,'文件管理',2,'/system/file','system/file','file:list','file',5,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (15,1,'操作日志',2,'/system/log','system/log','log:list','log',6,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (16,7,'请假申请',3,'/approval/leave','approval/leave','leave:list','leave',4,1,1,'2026-11-16 19:47:42','2026-11-26 11:49:52',0);
INSERT INTO `sys_menu` VALUES (17,7,'加班申请',3,'/approval/overtime','approval/overtime','overtime:list','time',5,1,1,'2026-11-16 19:47:42','2026-11-26 14:58:17',0);
INSERT INTO `sys_menu` VALUES (18,7,'出差申请',3,'/approval/trip','approval/trip','businessTrip:list','guide',6,1,1,'2026-11-16 19:47:42','2026-11-26 14:58:19',0);
INSERT INTO `sys_menu` VALUES (19,7,'补卡申请',3,'/approval/clockRepair','approval/clockRepair','clockRepair:list','edit',8,1,1,'2026-11-16 19:47:42','2026-12-24 08:54:25',0);
INSERT INTO `sys_menu` VALUES (20,7,'离职申请',3,'/approval/resign','approval/resign','resignation:list','close',10,1,1,'2026-11-16 19:47:42','2026-12-24 08:56:46',0);
INSERT INTO `sys_menu` VALUES (21,7,'流程模板',3,'/approval/template','approval/template','approval:template:list','template',11,1,1,'2026-11-16 19:47:42','2026-12-24 08:56:46',0);
INSERT INTO `sys_menu` VALUES (22,7,'流程节点',3,'/approval/node','approval/node','approval:node:list','node',12,1,1,'2026-11-16 19:47:42','2026-12-24 08:56:46',0);
INSERT INTO `sys_menu` VALUES (23,7,'审批记录',3,'/approval/record','approval/record','approval:record:list','record',13,1,1,'2026-11-16 19:47:42','2026-12-24 08:56:46',0);
INSERT INTO `sys_menu` VALUES (24,8,'打卡日志',2,'/attendance/log','attendance/log','attendance:log:list','log',5,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (25,8,'排班管理',2,'/attendance/schedule','attendance/schedule','schedule:list','schedule',6,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (26,8,'工作日历',2,'/attendance/calendar','attendance/calendar','calendar:list','calendar',7,1,1,'2026-11-16 19:47:42','2026-11-16 19:47:42',0);
INSERT INTO `sys_menu` VALUES (27,7,'出差报销',1,'/admin/tripReimburse',NULL,'approval:tripReimburse',NULL,7,1,1,'2026-12-10 09:16:45','2026-12-10 09:16:45',0);
INSERT INTO `sys_menu` VALUES (28,7,'转正申请',3,'/approval/regular','approval/regular','regular:list','post',9,1,1,'2026-12-24 08:56:46','2026-12-24 08:56:46',0);
/*!40000 ALTER TABLE `sys_menu` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `sys_role_menu` WRITE;
/*!40000 ALTER TABLE `sys_role_menu` DISABLE KEYS */;
INSERT INTO `sys_role_menu` VALUES (40,1,1);
INSERT INTO `sys_role_menu` VALUES (41,1,2);
INSERT INTO `sys_role_menu` VALUES (42,1,3);
INSERT INTO `sys_role_menu` VALUES (43,1,4);
INSERT INTO `sys_role_menu` VALUES (44,1,5);
INSERT INTO `sys_role_menu` VALUES (45,1,6);
INSERT INTO `sys_role_menu` VALUES (46,1,7);
INSERT INTO `sys_role_menu` VALUES (47,1,8);
INSERT INTO `sys_role_menu` VALUES (48,1,9);
INSERT INTO `sys_role_menu` VALUES (49,1,10);
INSERT INTO `sys_role_menu` VALUES (50,1,11);
INSERT INTO `sys_role_menu` VALUES (51,1,13);
INSERT INTO `sys_role_menu` VALUES (52,1,14);
INSERT INTO `sys_role_menu` VALUES (53,1,15);
INSERT INTO `sys_role_menu` VALUES (54,1,16);
INSERT INTO `sys_role_menu` VALUES (55,1,17);
INSERT INTO `sys_role_menu` VALUES (56,1,18);
INSERT INTO `sys_role_menu` VALUES (57,1,19);
INSERT INTO `sys_role_menu` VALUES (58,1,20);
INSERT INTO `sys_role_menu` VALUES (59,1,21);
INSERT INTO `sys_role_menu` VALUES (60,1,22);
INSERT INTO `sys_role_menu` VALUES (61,1,23);
INSERT INTO `sys_role_menu` VALUES (62,1,24);
INSERT INTO `sys_role_menu` VALUES (63,1,25);
INSERT INTO `sys_role_menu` VALUES (64,1,26);
INSERT INTO `sys_role_menu` VALUES (65,1,27);
INSERT INTO `sys_role_menu` VALUES (68,1,28);
INSERT INTO `sys_role_menu` VALUES (11,2,4);
INSERT INTO `sys_role_menu` VALUES (12,2,5);
INSERT INTO `sys_role_menu` VALUES (13,2,6);
INSERT INTO `sys_role_menu` VALUES (14,2,7);
INSERT INTO `sys_role_menu` VALUES (15,2,8);
INSERT INTO `sys_role_menu` VALUES (16,2,9);
INSERT INTO `sys_role_menu` VALUES (17,2,10);
INSERT INTO `sys_role_menu` VALUES (66,2,27);
INSERT INTO `sys_role_menu` VALUES (18,3,6);
INSERT INTO `sys_role_menu` VALUES (19,3,7);
INSERT INTO `sys_role_menu` VALUES (20,3,8);
INSERT INTO `sys_role_menu` VALUES (21,3,10);
INSERT INTO `sys_role_menu` VALUES (67,3,27);
INSERT INTO `sys_role_menu` VALUES (22,4,7);
INSERT INTO `sys_role_menu` VALUES (23,4,10);
/*!40000 ALTER TABLE `sys_role_menu` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `sys_dept` WRITE;
/*!40000 ALTER TABLE `sys_dept` DISABLE KEYS */;
INSERT INTO `sys_dept` VALUES (1,0,'总公司',NULL,'020-88880000',0,'2026-11-16 19:46:49','2026-12-09 11:57:39',0);
INSERT INTO `sys_dept` VALUES (2,1,'技术研发部',3,'020-88880001',1,'2026-11-16 19:46:49','2026-11-16 19:46:49',0);
INSERT INTO `sys_dept` VALUES (3,1,'人事部',2,'020-88880002',2,'2026-11-16 19:46:49','2026-11-16 19:46:49',0);
INSERT INTO `sys_dept` VALUES (4,2,'UI设计组',11,'020-88880005',2,'2026-12-01 09:56:33','2026-12-15 16:11:28',0);
INSERT INTO `sys_dept` VALUES (5,2,'软件开发组',12,'020-88880006',3,'2026-12-01 15:01:48','2026-12-15 16:11:37',0);
INSERT INTO `sys_dept` VALUES (6,3,'人事组',13,'020-88880007',1,'2026-12-01 15:15:03','2026-12-15 16:11:48',0);
INSERT INTO `sys_dept` VALUES (7,3,'行政组',14,'020-88880008',2,'2026-12-01 15:15:03','2026-12-15 16:12:01',0);
/*!40000 ALTER TABLE `sys_dept` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `sys_post` WRITE;
/*!40000 ALTER TABLE `sys_post` DISABLE KEYS */;
INSERT INTO `sys_post` VALUES (1,'Java开发工程师',5,'后端开发岗位','2026-11-16 19:47:54','2026-12-02 20:01:39',0,'POST001',1,1,'后端开发岗位');
INSERT INTO `sys_post` VALUES (2,'人事专员',6,'负责员工人事事务','2026-11-16 19:47:54','2026-12-01 15:15:16',0,'POST002',2,1,'负责员工人事事务');
INSERT INTO `sys_post` VALUES (3,'部门经理',2,'管理部门员工，负责审批','2026-11-16 19:47:54','2026-12-01 09:09:53',0,'POST003',3,1,'管理部门员工');
INSERT INTO `sys_post` VALUES (4,'普通职员',5,'基层员工，可提交加班、离职等审批申请','2026-11-30 15:06:01','2026-12-01 15:21:57',0,'POST004',4,1,'基层员工');
INSERT INTO `sys_post` VALUES (5,'行政专员',7,'人事行政岗，负责内勤、资料整理','2026-11-30 15:06:01','2026-12-01 15:15:16',0,'POST005',5,1,'人事行政，负责内勤');
INSERT INTO `sys_post` VALUES (6,'前端开发',5,'负责项目前端页面开发、表单与交互实现','2026-12-01 09:27:09','2026-12-01 15:07:15',0,'POST006',6,1,'前端开发');
INSERT INTO `sys_post` VALUES (7,'测试工程师',4,'负责功能测试、bug验证，提交各类审批申请','2026-12-01 09:56:59','2026-12-01 14:24:44',0,'POST007',7,1,'测试页面功能');
INSERT INTO `sys_post` VALUES (8,'UI设计师',4,'负责页面UI、前端页面设计','2026-12-01 09:56:59','2026-12-14 10:42:35',0,'POST008',8,1,'UI设计');
/*!40000 ALTER TABLE `sys_post` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `sys_schedule` WRITE;
/*!40000 ALTER TABLE `sys_schedule` DISABLE KEYS */;
INSERT INTO `sys_schedule` VALUES (1,'标准朝九晚六','09:00:00','18:00:00','12:00:00','13:30:00',10,10,NULL,NULL,'2026-11-16 19:48:02','2026-12-14 15:43:37',0,1,2);
INSERT INTO `sys_schedule` VALUES (2,'晚班14-22','14:00:00','22:00:00','18:00:00','18:30:00',10,10,NULL,NULL,'2026-12-22 20:45:31','2026-12-25 09:12:04',1,1,4);
/*!40000 ALTER TABLE `sys_schedule` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `approval_flow_template` WRITE;
/*!40000 ALTER TABLE `approval_flow_template` DISABLE KEYS */;
INSERT INTO `approval_flow_template` VALUES (1,'LEAVE','请假申请','员工请假审批流程',1,'2026-11-16 19:47:57','2026-11-16 19:47:57',0);
INSERT INTO `approval_flow_template` VALUES (2,'OVERTIME','加班申请','员工加班审批流程',1,'2026-11-16 19:47:57','2026-11-16 19:47:57',0);
INSERT INTO `approval_flow_template` VALUES (3,'TRIP','出差申请','员工出差审批流程',1,'2026-11-16 19:47:57','2026-11-16 19:47:57',0);
INSERT INTO `approval_flow_template` VALUES (4,'RESIGN','离职申请','员工离职审批流程',1,'2026-11-16 19:47:57','2026-11-16 19:47:57',0);
INSERT INTO `approval_flow_template` VALUES (5,'CLOCK_REPAIR','补卡申请','忘打卡补卡流程',1,'2026-11-16 19:47:57','2026-11-16 19:47:57',0);
INSERT INTO `approval_flow_template` VALUES (6,'REGULAR','转正申请','员工试用期转正审批流程',1,'2026-12-16 08:46:03','2026-12-16 08:46:03',0);
/*!40000 ALTER TABLE `approval_flow_template` ENABLE KEYS */;
UNLOCK TABLES;

LOCK TABLES `approval_flow_node` WRITE;
/*!40000 ALTER TABLE `approval_flow_node` DISABLE KEYS */;
INSERT INTO `approval_flow_node` VALUES (1,1,'部门主管审批',1,'DEPT_LEADER','','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (2,1,'HR人事审批',2,'ROLE','HR','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (3,2,'部门主管审批',1,'DEPT_LEADER','','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (4,3,'部门主管审批',1,'DEPT_LEADER','','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (5,3,'HR人事审批',2,'ROLE','HR','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (6,4,'部门主管审批',1,'DEPT_LEADER','','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (7,4,'HR人事审批',2,'ROLE','HR','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (8,5,'部门主管审批',1,'DEPT_LEADER','','OR','2026-11-16 19:48:00','2026-11-16 19:48:00',0);
INSERT INTO `approval_flow_node` VALUES (9,6,'部门主管审批',1,'DEPT_LEADER','','OR','2026-12-16 08:46:03','2026-12-16 08:46:03',0);
INSERT INTO `approval_flow_node` VALUES (10,6,'HR人事审批',2,'ROLE','HR','OR','2026-12-16 08:46:03','2026-12-16 08:46:03',0);
/*!40000 ALTER TABLE `approval_flow_node` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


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

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` VALUES (1,1,1);
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;


-- ===== 初始管理员账号（默认密码 admin123，BCrypt 哈希存储，登录后请立即修改）=====
INSERT INTO `sys_user` (`id`,`username`,`password`,`emp_no`,`real_name`,`hire_date`,`formal_date`,`status`) VALUES (1,'admin','$2a$10$dulfNVJFMg.f/14nY6TexeUJJ.Nn0AG59u3PsnwAswnMkDu3CD1kS','EMP001','薛康','2026-01-01','2026-04-01',1);

