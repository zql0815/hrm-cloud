package com.hrm.common.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.entity.SysUser;

public interface SysUserService {
    PageInfo<SysUser> page(int pageNum, int pageSize);

    void add(SysUser sysUser);

    LoginVO login(String username, String password, String clientType);
}