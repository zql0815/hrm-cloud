# 和序 Hrmony

和序（Hrmony）人力资源管理系统。仓库根目录只放一个项目 **HRM_Sys**，项目内按「通用模块 + 前台模块 + 后台模块」拆分。

## 项目结构

```
hrm-system/                     git 仓库根
└── HRM_Sys/                    项目（Maven 父工程）
    ├── pom.xml                 父 POM：JDK17、SpringBoot 3.2.8、依赖版本统一管理
    ├── hrm-common/             通用模块（jar）：实体、Mapper、统一返回、异常、JWT 工具、公共用户服务
    ├── hrm-client/             前台模块（客户端）：员工端接口 + 页面，端口 8080
    └── hrm-admin/              后台模块（管理员端）：管理端接口 + 页面，端口 8081
```

| 模块 | 定位 | 内容 | 端口 |
| --- | --- | --- | --- |
| `hrm-common` | 通用 | 23 个实体、8 个 Mapper 及 XML、ResponseResult、BusinessException/ErrorCodeEnum、GlobalExceptionHandler、AssertUtil/JwtTemplate、SysUserService | — |
| `hrm-client` | 前台（客户端） | 登录 `/auth/login`、加班 `/api/overtime/*`、出差 `/api/trip/*`、请假、补卡 | 8080 |
| `hrm-admin` | 后台（管理员端） | 登录 `/system/user/login`、用户管理 `/system/user/*`、用户角色、排班 | 8081 |

## 技术栈

- Spring Boot 3.2.8 + JDK 17
- MyBatis（XML 在 `hrm-common/src/main/resources/mappers`）+ PageHelper + Druid + MySQL 8
- JWT（hutool-jwt）鉴权：`filter/AuthenFilter` 校验请求头 `token`，白名单放行登录与静态资源
- AOP 日志：`aspect/LogAspect` 打印 Controller 耗时
- Knife4j 接口文档：`http://localhost:端口/doc.html`
- 页面为 `static` 下的 HTML（Vue3 + Element Plus CDN + axios），无需 Node 环境

## 分层与包结构

```
com.hrm.common   config(GlobalConstant)  dto(ResponseResult/PageResult/LoginDTO/LoginVO)
                 entity(全部表实体)  exception(BusinessException/ErrorCodeEnum/GlobalExceptionHandler)
                 mapper(Mapper 接口)  service(SysUserService + impl)  utils(AssertUtil/JwtTemplate)
com.hrm.client   ClientApplication  annotation  aspect  config  controller(Auth/加班/出差/请假/补卡)  filter
                 service + service/impl（申请单业务）
com.hrm.admin    AdminApplication  annotation  aspect  config  controller(SysUser/SysUserRole/SysUserSchedule)
                 filter  service + service/impl
```

- 两个启动类都是 `@SpringBootApplication(scanBasePackages = "com.hrm")` + `@MapperScan("com.hrm.common.mapper")`，
  所以通用模块里的实体、Mapper、`JwtTemplate`、全局异常处理、`SysUserService` 都会被两个模块共用。
- 实体与 Mapper 只保留一份（在通用模块），前台/后台不要再各写一套。

## 组员上手（命令行全流程）

前置：装 Git、JDK 17、Maven（IDEA 自带的也行）。

```bash
# 1. 拉代码（务必带 -b dev，master 是空的）
git clone -b dev https://gitee.com/Xuekang0215/hrm-system.git
cd hrm-system

# 2. 首次配置提交身份（只做一次）
git config --global user.name "你的名字"
git config --global user.email "你的邮箱"

# 3. 装通用模块到本地仓库（前台/后台都依赖它）
mvn -f HRM_Sys/pom.xml clean install -DskipTests

# 4. 启动前台（客户端，8080）
mvn -f HRM_Sys/pom.xml -pl hrm-client -am spring-boot:run

# 5. 启动后台（管理员端，8081），另开一个终端
mvn -f HRM_Sys/pom.xml -pl hrm-admin -am spring-boot:run
```

日常同步代码：

```bash
git pull --rebase origin dev
```

想用 IDEA 的话：打开仓库根目录 `hrm-system`，再通过 `File → New → Module from Existing Sources` 选 `HRM_Sys/pom.xml` 导入，
然后直接运行 `com.hrm.client.ClientApplication` 和 `com.hrm.admin.AdminApplication`。

## 启动方式

1. 数据库已指向 `192.168.204.111 / hr_manage`（root/123456），如要改在各自 `application.yml` 里改。
2. IDEA 打开 `HRM_Sys/pom.xml` 作为 Maven 工程导入，等依赖下载完。
3. 命令行先装通用模块：`mvn -f HRM_Sys/pom.xml clean install`，再分别启动：
   - `com.hrm.client.ClientApplication`（8080）
   - `com.hrm.admin.AdminApplication`（8081）
4. 入口：
   - 客户端 `http://localhost:8080/pages/login.html`
   - 管理端 `http://localhost:8081/pages/login.html`
   - 文档 `http://localhost:8080/doc.html`、`http://localhost:8081/doc.html`

## 迁移状态

已完成迁移：实体类（23 张表）、Mapper 接口 + XML（8 组）、pom、application.yml、登录与用户/申请单接口、鉴权过滤器、日志切面、Cors 配置。

待补：

- `LeaveApplyMapper.xml` 目前是空模板（接口已有 `insert/selectAll/update/deleteById`），调用会报 `Invalid bound statement`，需要按表结构补 SQL
- 请假、补卡两个 Controller 还是空壳，待接业务
- 页面只有登录页和首页占位，业务页面待做

## 分支

- `master`：主分支
- `dev`：日常开发分支（当前结构改造在此分支）
