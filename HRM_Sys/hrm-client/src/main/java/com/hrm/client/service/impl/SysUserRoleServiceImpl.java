package com.hrm.client.service.impl;

import com.hrm.common.entity.SysUserRole;
import com.hrm.common.mapper.SysUserRoleMapper;

import com.hrm.client.service.SysUserRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SysUserRoleServiceImpl implements SysUserRoleService {

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Override
    public void add(SysUserRole sysUserRole) {
        sysUserRoleMapper.insert(sysUserRole);
    }
}