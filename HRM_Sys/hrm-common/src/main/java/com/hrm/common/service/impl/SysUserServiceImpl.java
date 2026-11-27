package com.hrm.common.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysUserRole;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import com.hrm.common.mapper.SysUserScheduleMapper;
import com.hrm.common.service.SysUserService;
import com.hrm.common.utils.AssertUtil;
import com.hrm.common.utils.JwtTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SysUserServiceImpl implements SysUserService {
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserScheduleMapper sysUserScheduleMapper;
    private final JwtTemplate jwtTemplate;

    public SysUserServiceImpl(SysUserMapper sysUserMapper,
                              SysUserRoleMapper sysUserRoleMapper,
                              SysRoleMapper sysRoleMapper,
                              SysUserScheduleMapper sysUserScheduleMapper,
                              JwtTemplate jwtTemplate) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserScheduleMapper = sysUserScheduleMapper;
        this.jwtTemplate = jwtTemplate;
    }

    @Override
    public void resetPassword(String email, String newPassword) {
        SysUser sysUser = sysUserMapper.selectByEmail(email);
        AssertUtil.throwTf(sysUser == null, ErrorCodeEnum.USER_NOT_FOUND, "该邮箱未注册");

        SysUser update = new SysUser();
        update.setId(sysUser.getId());
        update.setPassword(newPassword);
        sysUserMapper.updateById(update);
    }

    @Override
    public PageInfo<SysUser> page(int pageNum, int pageSize) {
        return page(pageNum, pageSize, null, null, null, null);
    }

    @Override
    public PageInfo<SysUser> page(int pageNum, int pageSize, String username, String realName, String phone, Integer status) {
        return page(pageNum, pageSize, username, realName, phone, status, null, null, null, null);
    }

    @Override
    public PageInfo<SysUser> page(int pageNum, int pageSize, String username, String realName, String phone, Integer status,
                                   String empNo, Long deptId, String hireDateStart, String hireDateEnd) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysUser> sysUsers = sysUserMapper.selectList(username, realName, phone, status, empNo, deptId, hireDateStart, hireDateEnd);
        return new PageInfo<>(sysUsers);
    }

    @Override
    public SysUser getById(Integer id) {
        return sysUserMapper.selectById(id);
    }

    @Override
    @Transactional
    public void add(SysUser sysUser) {
        SysUser existUser = sysUserMapper.selectByUsername(sysUser.getUsername());
        AssertUtil.throwTf(existUser != null, ErrorCodeEnum.USERNAME_ALREADY_EXISTS);
        if (sysUser.getStatus() == null) {
            sysUser.setStatus(1);
        }
        sysUserMapper.insert(sysUser);

        Long userId = Long.valueOf(sysUser.getId());

        SysRole empRole = sysRoleMapper.selectByRoleKey(GlobalConstant.ROLE_KEY_EMP);
        if (empRole != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(empRole.getId());
            sysUserRoleMapper.insert(userRole);
        }

        SysUserSchedule userSchedule = new SysUserSchedule();
        userSchedule.setUserId(userId);
        userSchedule.setScheduleId(1L);
        userSchedule.setEffectiveDate(LocalDate.now());
        sysUserScheduleMapper.insert(userSchedule);
    }

    @Override
    @Transactional
    public void update(SysUser sysUser) {
        SysUser existUser = sysUserMapper.selectById(sysUser.getId());
        AssertUtil.throwTf(existUser == null, ErrorCodeEnum.USER_NOT_FOUND);

        if (sysUser.getUsername() != null && !sysUser.getUsername().equals(existUser.getUsername())) {
            SysUser sameName = sysUserMapper.selectByUsername(sysUser.getUsername());
            AssertUtil.throwTf(sameName != null, ErrorCodeEnum.USERNAME_ALREADY_EXISTS);
        }
        sysUserMapper.updateById(sysUser);
    }

    @Override
    @Transactional
    public void softDelete(Integer id) {
        SysUser existUser = sysUserMapper.selectById(id);
        AssertUtil.throwTf(existUser == null, ErrorCodeEnum.USER_NOT_FOUND);
        sysUserMapper.softDeleteById(id);
    }

    @Override
    public LoginVO login(LoginDTO loginDTO, String clientType) {
        String username = loginDTO.getUsername();
        String password = loginDTO.getPassword();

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

        boolean remember = loginDTO.getRemember() != null && loginDTO.getRemember();
        int tokenSeconds = remember ? 3 * 24 * 3600 : 24 * 3600;
        String token = jwtTemplate.createTokenBySeconds(payload, tokenSeconds);

        return new LoginVO(token, Long.valueOf(sysUser.getId()), sysUser.getUsername(), sysUser.getRealName(), roleKeysStr, sysUser.getAvatar());
    }

    @Override
    public void updateAvatar(Integer id, String avatarUrl) {
        SysUser existUser = sysUserMapper.selectById(id);
        AssertUtil.throwTf(existUser == null, ErrorCodeEnum.USER_NOT_FOUND);
        SysUser update = new SysUser();
        update.setId(id);
        update.setAvatar(avatarUrl);
        sysUserMapper.updateById(update);
    }

    @Override
    @Transactional
    public void bindRoles(Long userId, List<Long> roleIds) {
        SysUser exist = sysUserMapper.selectById(userId.intValue());
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.USER_NOT_FOUND);

        sysUserRoleMapper.deleteByUserId(userId);
        if (roleIds != null && !roleIds.isEmpty()) {
            sysUserRoleMapper.batchInsert(userId, roleIds);
        }
    }

    @Override
    public SysUser getByEmail(String email) {
        return sysUserMapper.selectByEmail(email);
    }
}