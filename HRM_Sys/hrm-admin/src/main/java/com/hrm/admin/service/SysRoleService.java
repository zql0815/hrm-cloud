package com.hrm.admin.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;

import java.util.List;

public interface SysRoleService {

    PageInfo<SysRole> pageRoles(int pageNum, int pageSize, String roleName, String roleKey, Integer status);

    List<SysRole> listRoles();

    SysRole getById(Long id);

    void add(SysRole sysRole);

    void update(SysRole sysRole);

    void delete(Long id);

    List<Long> getMenuIdsByRoleId(Long roleId);

    void bindMenu(Long roleId, List<Long> menuIds);

    List<SysMenu> getMenuTreeByUserId(Long userId);
}