package com.hrm.common.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import com.hrm.common.service.SysUserService;
import com.hrm.common.utils.AssertUtil;
import com.hrm.common.utils.JwtTemplate;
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
    public LoginVO login(String username, String password, String clientType) {
        SysUser sysUser = sysUserMapper.selectByUsername(username);
        AssertUtil.throwTf(sysUser == null, ErrorCodeEnum.USER_NOT_FOUND);
        AssertUtil.throwTf(!password.equals(sysUser.getPassword()), ErrorCodeEnum.PASSWORD_ERROR);
        AssertUtil.throwTf(sysUser.getStatus() != null && sysUser.getStatus() == 0, ErrorCodeEnum.USER_DISABLED);

        List<Long> roleIds = sysUserRoleMapper.selectRoleIdsByUserId(Long.valueOf(sysUser.getId()));
        List<String> roleKeys = roleIds.stream()
                .map(sysRoleMapper::selectById)
                .filter(r -> r != null)
                .map(SysRole::getRoleKey)
                .collect(Collectors.toList());

        boolean hasAdminSideRole = roleKeys.stream().anyMatch(k ->
                k.equalsIgnoreCase(GlobalConstant.ROLE_KEY_ADMIN)
                        || k.equalsIgnoreCase(GlobalConstant.ROLE_KEY_HR)
                        || k.equalsIgnoreCase(GlobalConstant.ROLE_KEY_LEADER));

        if (GlobalConstant.CLIENT_TYPE_ADMIN.equals(clientType)) {
            AssertUtil.throwTf(!hasAdminSideRole, ErrorCodeEnum.ROLE_DENIED);
        }

        String roleKeysStr = String.join(",", roleKeys);
        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", sysUser.getId());
        payload.put("username", sysUser.getUsername());
        payload.put("roleKey", roleKeysStr);
        payload.put("clientType", clientType);
        String token = jwtTemplate.createToken(payload);

        return new LoginVO(token, Long.valueOf(sysUser.getId()), sysUser.getUsername(), sysUser.getRealName(), roleKeysStr);
    }
}