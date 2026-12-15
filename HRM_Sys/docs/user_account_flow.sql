-- 入职建档 / 客户端注册流程改造：
-- 1. 人事先在管理端入职建档，系统自动生成工号，账号先留空（待注册）；
-- 2. 员工凭工号在客户端注册，后端匹配档案后回填登录账号与密码。
-- 因此 sys_user.username / password 允许为空（多条空账号不影响唯一索引，MySQL 唯一索引允许多个 NULL）。

ALTER TABLE sys_user MODIFY username varchar(50) NULL;
ALTER TABLE sys_user MODIFY password varchar(100) NULL;
