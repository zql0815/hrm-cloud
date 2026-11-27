package com.hrm.common.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.entity.SysUser;

import java.util.List;

public interface SysUserService {
    void resetPassword(String email, String newPassword);  // 重置密码

    PageInfo<SysUser> page(int pageNum, int pageSize);

    PageInfo<SysUser> page(int pageNum, int pageSize, String username, String realName, String phone, Integer status);

    PageInfo<SysUser> page(int pageNum, int pageSize, String username, String realName, String phone, Integer status,
                           String empNo, Long deptId, String hireDateStart, String hireDateEnd);

    SysUser getById(Integer id);

    void add(SysUser sysUser);

    void update(SysUser sysUser);

    void softDelete(Integer id);

    LoginVO login(LoginDTO loginDTO, String clientType);

    void updateAvatar(Integer id, String avatarUrl);

    void bindRoles(Long userId, List<Long> roleIds);

    SysUser getByEmail(String email);
}