package com.hrm.backend.entity;

import lombok.Data;

@Data
//用户-角色中间表（支持一人多角色）
public class SysUserRole {
    private Long id; //主键ID
    private Long userId; //用户ID (sys_user.id)
    private Long roleId; //角色ID (sys_role.id)

}
