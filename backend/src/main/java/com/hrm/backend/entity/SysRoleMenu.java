package com.hrm.backend.entity;

import lombok.Data;

@Data
//角色-菜单中间表（角色拥有哪些菜单/权限）
public class SysRoleMenu {
    private Long id; //主键ID
    private Long roleId; //角色ID (sys_role.id)
    private Long menuId; //菜单/权限ID (sys_menu.id)

}
