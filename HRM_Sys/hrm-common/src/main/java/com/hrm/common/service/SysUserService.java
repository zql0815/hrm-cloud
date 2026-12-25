package com.hrm.common.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.SysUserQueryDTO;
import com.hrm.common.entity.SysUser;

import java.util.List;

public interface SysUserService {
    void resetPassword(String email, String newPassword);  // 重置密码

    PageInfo<SysUser> page(SysUserQueryDTO query);

    /** 全量 id + 姓名，供审批等页面显示人名，不受登录人可见范围限制 */
    List<SysUser> listBrief();

    SysUser getById(Integer id);

    void add(SysUser sysUser);

    void registerByEmpNo(SysUser sysUser);

    void update(SysUser sysUser);

    void softDelete(Integer id);

    LoginVO login(LoginDTO loginDTO, String clientType);

    void updateAvatar(Integer id, String avatarUrl);

    void bindRoles(Long userId, List<Long> roleIds);

    SysUser getByEmail(String email);
}