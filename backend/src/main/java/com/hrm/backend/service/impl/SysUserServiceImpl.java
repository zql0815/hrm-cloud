package com.hrm.backend.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.backend.dto.LoginVO;
import com.hrm.backend.entity.SysRole;
import com.hrm.backend.entity.SysUser;
import com.hrm.backend.exception.ErrorCodeEnum;
import com.hrm.backend.mapper.SysRoleMapper;
import com.hrm.backend.mapper.SysUserMapper;
import com.hrm.backend.mapper.SysUserRoleMapper;
import com.hrm.backend.service.SysUserService;
import com.hrm.backend.utils.AssertUtil;
import com.hrm.backend.utils.JwtTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SysUserServiceImpl implements SysUserService {
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final JwtTemplate jwtTemplate;

    public SysUserServiceImpl(SysUserMapper sysUserMapper,
                              SysUserRoleMapper sysUserRoleMapper,
                              SysRoleMapper sysRoleMapper,
                              JwtTemplate jwtTemplate) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.jwtTemplate = jwtTemplate;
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

    @Override
    public LoginVO login(String username, String password) {
        SysUser sysUser = sysUserMapper.selectByUsername(username);
        // 校验用户是否存在
        AssertUtil.throwTf(sysUser == null, ErrorCodeEnum.USER_NOT_FOUND);
        // 校验密码是否正确
        AssertUtil.throwTf(!password.equals(sysUser.getPassword()), ErrorCodeEnum.PASSWORD_ERROR);
        // 校验用户是否被停用
        AssertUtil.throwTf(sysUser.getStatus() != null && sysUser.getStatus() == 0, ErrorCodeEnum.USER_DISABLED);

        List<Long> roleIds = sysUserRoleMapper.selectRoleIdsByUserId(Long.valueOf(sysUser.getId()));
        String roleKeys = roleIds.stream()
                .map(sysRoleMapper::selectById)
                .filter(r -> r != null)
                .map(SysRole::getRoleKey)
                .collect(Collectors.joining(","));

        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", sysUser.getId());
        payload.put("username", sysUser.getUsername());
        payload.put("roleKey", roleKeys);
        String token = jwtTemplate.createToken(payload);

        return new LoginVO(token, Long.valueOf(sysUser.getId()), sysUser.getUsername(), sysUser.getRealName(), roleKeys);
    }
}