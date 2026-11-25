package com.hrm.client.service.impl;

import com.hrm.client.service.UserService;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;

    public UserServiceImpl(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public void add(SysUser sysUser) {
        sysUserMapper.insert(sysUser);
    }

}