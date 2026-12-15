package com.hrm.common.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
// 系统用户实体类
public class SysUser {
    private Integer id;             // 用户ID，主键
    private String username;        // 登录用户名
    private String password;        // 登录密码
    private String empNo;          // 员工编号
    private String realName;       // 真实姓名
    private Integer sex;            // 性别：0女 1男 2未知
    private String idCard;          // 身份证号
    private String phone;           // 手机号码
    private String email;           // 电子邮箱
    private String emergencyContact;// 紧急联系人姓名
    private String emergencyPhone;  // 紧急联系人电话
    private Long deptId;            // 所属部门ID
    private Long postId;            // 岗位ID
    private LocalDate hireDate;     // 入职日期
    private LocalDate formalDate;   // 转正日期
    private LocalDate resignDate;   // 离职日期
    private String avatar;          // 头像URL
    private Integer status;         // 账号状态，0-停用，1-正常
    private LocalDateTime createTime;// 创建时间
    private LocalDateTime updateTime;// 更新时间
    private Integer isDeleted;      // 逻辑删除标识，0-未删除，1-已删除

    private String deptName;        // 部门名称（非数据库字段，JOIN 查询得出）
    private String postName;        // 岗位名称（非数据库字段，JOIN 查询得出）
    private String roleNames;       // 角色名称，多个用、分隔（非数据库字段，JOIN 查询得出）
}