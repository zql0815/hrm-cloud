package com.hrm.admin.service;

import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;

import java.util.List;

public interface SysRoleService {

    List<SysRole> listRoles();

    List<SysMenu> getMenuTreeByUserId(Long userId);
}