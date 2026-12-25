package com.hrm.common.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.SysUserQueryDTO;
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
import com.hrm.common.utils.PasswordUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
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
        update.setPassword(PasswordUtil.encode(newPassword));
        sysUserMapper.updateById(update);
    }

    @Override
    public PageInfo<SysUser> page(SysUserQueryDTO query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        List<SysUser> sysUsers = sysUserMapper.selectList(
                query.getUsername(), query.getRealName(), query.getPhone(), query.getStatus(),
                query.getEmpNo(), query.getDeptId(), query.getHireDateStart(), query.getHireDateEnd(),
                query.getExcludeUserId(), query.getHideRoleKeys());
        sysUsers.forEach(this::resolveAvatar);
        return new PageInfo<>(sysUsers);
    }

    @Override
    public List<SysUser> listBrief() {
        return sysUserMapper.selectBrief();
    }

    @Override
    public SysUser getById(Integer id) {        SysUser u = sysUserMapper.selectById(id);
        resolveAvatar(u);
        return u;
    }

    @Override
    @Transactional
    public void add(SysUser sysUser) {
        validatePhone(sysUser);
        // 入职建档：系统自动生成工号，登录账号等员工注册后再开通
        if (sysUser.getEmpNo() == null || sysUser.getEmpNo().isBlank()) {
            sysUser.setEmpNo(generateEmpNo());
        }
        sysUser.setUsername(null);
        sysUser.setPassword(null);
        if (sysUser.getStatus() == null) {
            sysUser.setStatus(0); // 待注册激活
        }
        if (sysUser.getHireDate() == null) {
            sysUser.setHireDate(LocalDate.now());
        }
        if (sysUser.getFormalDate() == null) {
            sysUser.setFormalDate(LocalDate.now().plusMonths(3));
        }
        sysUserMapper.insert(sysUser);

        Integer userId = sysUser.getId();

        SysRole empRole = sysRoleMapper.selectByRoleKey(GlobalConstant.ROLE_KEY_EMP);
        if (empRole != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(Long.valueOf(userId));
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
    public void registerByEmpNo(SysUser sysUser) {
        String empNo = sysUser.getEmpNo();
        AssertUtil.throwTf(empNo == null || empNo.isBlank(), ErrorCodeEnum.PARAM_ERROR, "请填写工号");
        SysUser pending = sysUserMapper.selectByEmpNo(empNo.trim());
        AssertUtil.throwTf(pending == null, ErrorCodeEnum.USER_NOT_FOUND, "工号不存在，请联系人事");
        AssertUtil.throwTf(pending.getUsername() != null, ErrorCodeEnum.PARAM_ERROR, "该工号已注册账号，请勿重复注册");
        AssertUtil.throwTf(sysUser.getRealName() == null || sysUser.getRealName().isBlank()
                || !sysUser.getRealName().equals(pending.getRealName()),
                ErrorCodeEnum.PARAM_ERROR, "姓名与工号档案不一致");
        AssertUtil.throwTf(sysUser.getUsername() == null || sysUser.getUsername().isBlank(),
                ErrorCodeEnum.PARAM_ERROR, "登录账号不能为空");
        AssertUtil.throwTf(sysUser.getPassword() == null || sysUser.getPassword().length() < 6,
                ErrorCodeEnum.PARAM_ERROR, "密码至少6位");
        SysUser existUser = sysUserMapper.selectByUsername(sysUser.getUsername());
        AssertUtil.throwTf(existUser != null, ErrorCodeEnum.USERNAME_ALREADY_EXISTS);
        // 邮箱以档案为准：档案已填邮箱则必须一致，未填则允许回填
        if (pending.getEmail() != null && !pending.getEmail().isBlank()
                && !pending.getEmail().equalsIgnoreCase(sysUser.getEmail())) {
            AssertUtil.throwTf(true, ErrorCodeEnum.PARAM_ERROR, "邮箱与工号档案不一致");
        }

        SysUser update = new SysUser();
        update.setId(pending.getId());
        update.setUsername(sysUser.getUsername());
        update.setPassword(PasswordUtil.encode(sysUser.getPassword()));
        update.setPhone(sysUser.getPhone());
        update.setEmail(sysUser.getEmail());
        update.setStatus(1);
        sysUserMapper.updateById(update);
    }

    private String generateEmpNo() {
        Integer max = sysUserMapper.selectMaxEmpSeq();
        int next = (max == null ? 0 : max) + 1;
        return String.format("EMP%03d", next);
    }

    private void validatePhone(SysUser sysUser) {
        String phone = sysUser.getPhone();
        if (phone != null && !phone.isBlank()) {
            AssertUtil.throwTf(!phone.matches("^1[3-9]\\d{9}$"),
                    ErrorCodeEnum.PARAM_ERROR, "手机号格式不正确");
        }
    }

    @Override
    @Transactional
    public void update(SysUser sysUser) {
        validatePhone(sysUser);
        SysUser existUser = sysUserMapper.selectById(sysUser.getId());
        AssertUtil.throwTf(existUser == null, ErrorCodeEnum.USER_NOT_FOUND);

        if (sysUser.getUsername() != null && !sysUser.getUsername().equals(existUser.getUsername())) {
            SysUser sameName = sysUserMapper.selectByUsername(sysUser.getUsername());
            AssertUtil.throwTf(sameName != null, ErrorCodeEnum.USERNAME_ALREADY_EXISTS);
        }
        // 防御：如果更新请求里带了密码，一律哈希后再落库，杜绝明文写入
        if (sysUser.getPassword() != null && !sysUser.getPassword().isBlank()
                && !PasswordUtil.isHashed(sysUser.getPassword())) {
            sysUser.setPassword(PasswordUtil.encode(sysUser.getPassword()));
        }
        sysUserMapper.updateById(sysUser);
    }

    @Override
    @Transactional
    public void softDelete(Integer id) {
        SysUser existUser = sysUserMapper.selectById(id);
        AssertUtil.throwTf(existUser == null, ErrorCodeEnum.USER_NOT_FOUND);
        // 只有已离职的账号才允许删除：离职审批通过后会把账号停用并写上离职日期
        boolean resigned = existUser.getResignDate() != null
                || (existUser.getStatus() != null && existUser.getStatus() == 0);
        if (!resigned) {
            throw new RuntimeException("该员工还没离职，不能删除；请先提交离职申请，审批通过后才能删除");
        }
        sysUserMapper.softDeleteById(id);
    }

    @Override
    public LoginVO login(LoginDTO loginDTO, String clientType) {
        String username = loginDTO.getUsername();
        String password = loginDTO.getPassword();

        SysUser sysUser = sysUserMapper.selectByUsername(username);
        AssertUtil.throwTf(sysUser == null || !PasswordUtil.matches(password, sysUser.getPassword()), ErrorCodeEnum.PASSWORD_ERROR);
        AssertUtil.throwTf(sysUser.getStatus() != null && sysUser.getStatus() == 0, ErrorCodeEnum.USER_DISABLED);
        // 渐进迁移：遗留明文密码登录成功后，立即升级为 BCrypt 哈希，老账号无感知
        if (!PasswordUtil.isHashed(sysUser.getPassword())) {
            SysUser upgrade = new SysUser();
            upgrade.setId(sysUser.getId());
            upgrade.setPassword(PasswordUtil.encode(password));
            sysUserMapper.updateById(upgrade);
        }
        resolveAvatar(sysUser);

        List<Long> roleIds = sysUserRoleMapper.selectRoleIdsByUserId(Long.valueOf(sysUser.getId()));
        List<String> roleKeys = roleIds.stream()
                .map(sysRoleMapper::selectById)
                .filter(r -> r != null)
                .map(SysRole::getRoleKey)
                .collect(Collectors.toList());

        String roleKeysStr = String.join(",", roleKeys);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", sysUser.getId());
        payload.put("username", sysUser.getUsername());
        payload.put("roleKey", roleKeysStr);
        payload.put("clientType", clientType);

        boolean remember = loginDTO.getRemember() != null && loginDTO.getRemember();
        int tokenSeconds = remember ? 3 * 24 * 3600 : 24 * 3600;
        String token = jwtTemplate.createTokenBySeconds(payload, tokenSeconds);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUserId(Long.valueOf(sysUser.getId()));
        vo.setUsername(sysUser.getUsername());
        vo.setRealName(sysUser.getRealName());
        vo.setRoleKey(roleKeysStr);
        vo.setAvatar(sysUser.getAvatar());
        return vo;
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
        SysUser u = sysUserMapper.selectByEmail(email);
        resolveAvatar(u);
        return u;
    }

    private void resolveAvatar(SysUser u) {
        if (u == null) return;
        String avatar = u.getAvatar();
        if (avatar != null && (avatar.startsWith("data:image") || avatar.startsWith("http://") || avatar.startsWith("https://"))) {
            return;
        }
        u.setAvatar(buildDefaultAvatar(u.getRealName(), u.getUsername(), u.getId()));
    }

    private String buildDefaultAvatar(String realName, String username, Integer id) {
        String initial = "?";
        if (realName != null && !realName.isBlank()) {
            initial = realName.substring(0, 1);
        } else if (username != null && !username.isBlank()) {
            initial = username.substring(0, 1).toUpperCase();
        }
        int hash = (initial + id).hashCode();
        String[] palette = {"#4b6bf5", "#12AC5F", "#EF8C25", "#D2582A", "#6E737B",
                "#8A5CF6", "#3BAFDA", "#E84393", "#FDCB6E", "#00B894"};
        String color = palette[Math.abs(hash) % palette.length];
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>"
                + "<circle cx='50' cy='50' r='50' fill='" + color + "'/>"
                + "<text x='50' y='50' text-anchor='middle' dominant-baseline='central'"
                + " fill='white' font-size='44' font-family='Microsoft YaHei,Arial,sans-serif'"
                + " font-weight='600'>" + initial + "</text>"
                + "</svg>";
        return "data:image/svg+xml;base64," + Base64.getEncoder().encodeToString(svg.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}