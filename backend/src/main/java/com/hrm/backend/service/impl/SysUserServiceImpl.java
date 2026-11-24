package com.hrm.backend.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.backend.entity.SysUser;
import com.hrm.backend.mapper.SysUserMapper;
import com.hrm.backend.service.SysUserService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysUserServiceImpl implements SysUserService {
    private final SysUserMapper sysUserMapper;

    public SysUserServiceImpl(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public PageInfo<SysUser> page(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysUser> sysUsers = sysUserMapper.selectAll();
        PageInfo<SysUser> pageInfo = new PageInfo(sysUsers);
        return pageInfo;
    }
    @Override
    public void add(SysUser sysUser) {
        sysUserMapper.insert(sysUser);
    }

}