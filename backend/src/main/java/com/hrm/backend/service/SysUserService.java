package com.hrm.backend.service;

import com.github.pagehelper.PageInfo;
import com.hrm.backend.dto.LoginVO;
import com.hrm.backend.entity.SysUser;

public interface SysUserService {
    PageInfo<SysUser> page(int pageNum, int pageSize);

    void add(SysUser sysUser);

    LoginVO login(String username, String password);
}