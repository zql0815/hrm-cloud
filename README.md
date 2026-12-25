# 和序 Hrmony

和序（Hrmony）人力资源管理系统：员工自助门户 + 管理后台双端分离，覆盖员工「入职 → 考勤 → 审批 → 转正 → 离职」全生命周期。

## 项目结构

```
hrm-system/                     git 仓库根
└── HRM_Sys/                    Maven 父工程（JDK 17 / Spring Boot 3.2.8）
    ├── hrm-common/             通用模块：实体、Mapper+XML、统一返回、异常、JWT/密码工具、公共用户服务、AOP 日志
    ├── hrm-client/             员工门户（8080）：登录注册、打卡、申请、日历、消息、AI 助手
    ├── hrm-admin/              管理后台（8081）：组织人事、考勤管理、审批中心、公告、系统管理
    └── docs/                   建库脚本、增量 SQL、AI 接入说明
```

## 技术栈

| 层 | 技术 | 用途 |
| --- | --- | --- |
| 后端框架 | Spring Boot 3.2.8 + JDK 17 | 双进程独立部署 |
| 持久层 | MyBatis（XML）+ PageHelper + Druid + MySQL 8 | 29 张表，实体/Mapper 集中在 common |
| 鉴权 | JWT（hutool-jwt）+ AuthenFilter | 请求头 `token`；记住我 3 天 / 普通 1 天 |
| 密码安全 | BCrypt（hutool-crypto） | 加盐哈希入库；遗留明文登录时自动升级（渐进迁移） |
| 缓存 | Redis（Spring Data Redis） | 邮箱验证码 TTL 5 分钟；Redis 不可用自动降级内存 |
| 邮件 | Spring Mail（QQ SMTP） | 注册 / 重置密码验证码 |
| 日志 | AOP 切面 + 操作日志表 | 业务化展示，保留 30 天自动清理 |
| 接口文档 | Knife4j（OpenAPI3） | `http://localhost:端口/doc.html` |
| 前端 | Vue3 + Element Plus + axios（静态页，免 Node） | 员工门户 / 管理后台 |
| AI 助手 | 火山方舟 Ark API | HR 问答，缺 key 时本地关键词兜底 |
| 定时任务 | Spring Scheduling | 出差到期自动完成等 |

## 功能清单

- **入职注册**：人事建档自动生成工号 → 员工凭工号注册（邮箱验证码 + 手机号校验）
- **登录**：统一登录页按角色分流双端；记住我；JWT 鉴权
- **考勤**：按排班动态打卡窗口、月历热力图、工作日历（法定节假日/调休）、排班管理、补卡（2 天窗口）
- **审批中心**：请假 / 加班 / 出差 / 报销 / 补卡 / 转正 / 离职七类申请；**系统按规则自动流转**（请假≥3天、出差≥3天或预估≥2000、加班≥8h → HR；报销超预算或≥2000 → Admin；转正/离职固定主管→HR）；任一级驳回即终结；待办红色角标
- **转正**：两级审批通过后自动落转正日期并广播全员公告
- **消息公告**：站内消息实时推送、公告已读管理
- **系统管理**：用户/角色/菜单/部门/岗位、操作日志、文件管理

## 快速开始

前置：Git、JDK 17、Maven、MySQL 8、Redis（可选，没有也能跑）。

```bash
# 1. 拉代码（日常开发在 dev 分支）
git clone -b dev https://gitee.com/Xuekang0215/hrm-system.git
cd hrm-system

# 2. 建库导数据（先结构后种子）
mysql -uroot -p -e "CREATE DATABASE hr_manage DEFAULT CHARSET utf8mb4"
mysql -uroot -p hr_manage < HRM_Sys/docs/hr_manage_schema.sql
mysql -uroot -p hr_manage < HRM_Sys/docs/hr_manage_seed.sql

# 3. 配置本地密钥（不进 git）：复制模板为 application-local.yml 并填值
#    HRM_Sys/hrm-client/src/main/resources/application-local.example.yml
#    需要填：SMTP 授权码、Redis 密码、Ark api-key；数据库地址在 application.yml 改

# 4. 安装通用模块并启动双端
mvn -f HRM_Sys/pom.xml clean install -DskipTests
mvn -f HRM_Sys/pom.xml -pl hrm-client -am spring-boot:run   # 8080
mvn -f HRM_Sys/pom.xml -pl hrm-admin  -am spring-boot:run   # 8081（另开终端）
```

入口：

- 员工门户 `http://localhost:8080/pages/login.html`
- 管理后台 `http://localhost:8081`（未登录自动跳统一登录页）
- 接口文档 `http://localhost:8080/doc.html`、`http://localhost:8081/doc.html`
- 种子管理员：**admin / admin123**（登录后请立即修改）；员工账号走「人事建档 → 员工注册」开通

## 测试

```bash
mvn -f HRM_Sys/pom.xml test
```

覆盖：BCrypt 哈希/校验/明文兼容/加盐随机性、JWT 签发/验签/过期/篡改拒绝（9 个用例）。

## 安全约定

- 真实密钥（SMTP 授权码、Redis 密码、Ark key）只放 `application-local.yml`（已 gitignore）或环境变量，`application.yml` 只留空默认值
- 密码 BCrypt 加盐哈希，库里无明文；老账号登录一次即自动升级
- JWT 开发默认密钥仅供本地联调，部署用 `JWT_SECRET` 环境变量覆盖

## 分支

- `master`：稳定分支（发布合并）
- `dev`：日常开发，提交前先 `git pull --rebase origin dev`