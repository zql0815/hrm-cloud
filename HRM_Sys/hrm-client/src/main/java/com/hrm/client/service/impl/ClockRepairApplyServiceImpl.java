package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.ClockRepairApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.ClockRepairApply;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClockRepairApplyServiceImpl implements ClockRepairApplyService {

    /** 补卡最多能往前补几天，前端 repairDateRange 用的是同一个口径 */
    private static final int REPAIR_DAYS_BACK = 2;

    private final ClockRepairApplyMapper applyMapper;
    private final AttendanceService attendanceService;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public ClockRepairApplyServiceImpl(ClockRepairApplyMapper applyMapper,
                                       AttendanceService attendanceService,
                                       SysUserMapper userMapper,
                                       SysDeptMapper deptMapper,
                                       SysRoleMapper roleMapper,
                                       SysUserRoleMapper userRoleMapper) {
        this.applyMapper = applyMapper;
        this.attendanceService = attendanceService;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    @Transactional
    public void add(ClockRepairApply apply) {
        checkRepairWindow(apply);
        apply.setAuditLevel(1);
        apply.setAuditStatus("pending");
        apply.setTemplateId(null);
        apply.setCurrentNodeId(null);
        apply.setCurrentAuditorId(findFirstAuditor(apply.getUserId()));
        applyMapper.insert(apply);
    }

    /**
     * 补卡只能补最近 REPAIR_DAYS_BACK 天内、且不晚于当前时刻。
     * 前端会把超期的驳回项从待办里摘掉，这里再兜一道，防止直接调接口绕过。
     */
    private void checkRepairWindow(ClockRepairApply apply) {
        LocalDateTime target = apply.getTargetClockTime();
        if (target == null) {
            throw new RuntimeException("请选择补卡时间");
        }
        LocalDate day = target.toLocalDate();
        LocalDate today = LocalDate.now();
        if (day.isAfter(today)) {
            throw new RuntimeException("不能补未来日期的卡");
        }
        if (day.isBefore(today.minusDays(REPAIR_DAYS_BACK))) {
            throw new RuntimeException("只能补最近 " + REPAIR_DAYS_BACK + " 天内的打卡记录，该日期已超出补卡时限");
        }
        if (target.isAfter(LocalDateTime.now())) {
            throw new RuntimeException("补卡时间不能晚于当前时间");
        }
    }

    private Long findFirstAuditor(Long applicantUserId) {
        if (applicantUserId == null) return findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        SysUser applicant = userMapper.selectById(applicantUserId.intValue());
        if (applicant != null && applicant.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(applicant.getDeptId());
            if (dept != null && dept.getLeaderId() != null) {
                return dept.getLeaderId();
            }
        }
        Long leader = findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        if (leader != null) return leader;
        return findRoleFallback(GlobalConstant.ROLE_KEY_ADMIN);
    }

    private Long findRoleFallback(String roleKey) {
        SysRole role = roleMapper.selectByRoleKey(roleKey);
        if (role != null && role.getId() != null) {
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
            if (userIds != null && !userIds.isEmpty()) {
                return userIds.get(0);
            }
        }
        return null;
    }

    @Override
    @Transactional
    public void edit(ClockRepairApply apply) {
        ClockRepairApply before = applyMapper.selectById(apply.getId());
        applyMapper.update(apply);
        triggerRecalcIfStatusChanged(before, apply);
    }

    @Override
    public ClockRepairApply getById(Long id) {
        return applyMapper.selectById(id);
    }

    @Override
    public List<ClockRepairApply> getMine(Long userId) {
        return applyMapper.selectByUserId(userId);
    }

    @Override
    public List<ClockRepairApply> getAll() {
        return applyMapper.selectAll();
    }

    @Override
    @Transactional
    public void updateAuditStatus(Long id, String auditStatus, Long auditorId) {
        ClockRepairApply apply = new ClockRepairApply();
        apply.setId(id);
        apply.setAuditStatus(auditStatus);
        apply.setCurrentAuditorId(auditorId);
        applyMapper.update(apply);
    }

    @Override
    @Transactional
    public void transfer(Long id, Long fromAuditorId, Long toAuditorId) {
        ClockRepairApply apply = new ClockRepairApply();
        apply.setId(id);
        apply.setCurrentAuditorId(toAuditorId);
        applyMapper.update(apply);
    }

    @Override
    @Transactional
    public void cancel(Long id) {
        ClockRepairApply before = applyMapper.selectById(id);
        if (before == null) return;
        ClockRepairApply update = new ClockRepairApply();
        update.setId(id);
        update.setAuditStatus("cancelled");
        applyMapper.update(update);
        triggerRecalcIfStatusChanged(before, update);
    }

    private void triggerRecalcIfStatusChanged(ClockRepairApply before, ClockRepairApply after) {
        if (before == null || before.getUserId() == null || before.getTargetClockTime() == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Long uid = before.getUserId();
        LocalDate date = before.getTargetClockTime().toLocalDate();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            try { attendanceService.recalcForUserAndDate(uid, date); } catch (Exception ignored) {}
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            try { attendanceService.recalcForUserAndDate(uid, date); } catch (Exception ignored) {}
        }
    }
}