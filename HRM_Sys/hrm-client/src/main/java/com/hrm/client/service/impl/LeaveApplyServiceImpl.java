package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.LeaveApplyService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.LeaveApply;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.LeaveApplyMapper;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class LeaveApplyServiceImpl implements LeaveApplyService {

    private static final int MAX_LEAVE_PER_MONTH = 3;

    private final LeaveApplyMapper leaveApplyMapper;
    private final AttendanceService attendanceService;
    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public LeaveApplyServiceImpl(LeaveApplyMapper leaveApplyMapper,
                                 AttendanceService attendanceService,
                                 SysUserMapper userMapper,
                                 SysDeptMapper deptMapper,
                                 SysRoleMapper roleMapper,
                                 SysUserRoleMapper userRoleMapper) {
        this.leaveApplyMapper = leaveApplyMapper;
        this.attendanceService = attendanceService;
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public void add(LeaveApply leaveApply) {
        validateMonthlyLimit(leaveApply.getUserId());
        validateDates(leaveApply);

        leaveApply.setAuditStatus("PENDING");
        leaveApply.setAuditLevel(1);
        leaveApply.setCreateTime(LocalDateTime.now());
        leaveApply.setTemplateId(null);
        leaveApply.setCurrentNodeId(null);
        leaveApply.setCurrentAuditorId(findFirstAuditor(leaveApply.getUserId()));

        leaveApplyMapper.insert(leaveApply);
    }

    private Integer findFirstAuditor(Integer applicantUserId) {
        if (applicantUserId == null) return findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        SysUser applicant = userMapper.selectById(applicantUserId);
        if (applicant != null && applicant.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(applicant.getDeptId());
            if (dept != null && dept.getLeaderId() != null) {
                return dept.getLeaderId().intValue();
            }
        }
        Integer leader = findRoleFallback(GlobalConstant.ROLE_KEY_LEADER);
        if (leader != null) return leader;
        return findRoleFallback(GlobalConstant.ROLE_KEY_ADMIN);
    }

    private Integer findRoleFallback(String roleKey) {
        SysRole role = roleMapper.selectByRoleKey(roleKey);
        if (role != null && role.getId() != null) {
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
            if (userIds != null && !userIds.isEmpty()) {
                return userIds.get(0).intValue();
            }
        }
        return null;
    }

    private void validateMonthlyLimit(Integer userId) {
        if (userId == null) return;
        YearMonth now = YearMonth.now();
        LocalDate start = now.atDay(1);
        LocalDate end = now.atEndOfMonth();
        long count = leaveApplyMapper.selectAll().stream()
                .filter(l -> userId.equals(l.getUserId()))
                .filter(l -> l.getCreateTime() != null)
                .filter(l -> !l.getCreateTime().toLocalDate().isBefore(start)
                        && !l.getCreateTime().toLocalDate().isAfter(end))
                .count();
        if (count >= MAX_LEAVE_PER_MONTH) {
            throw new RuntimeException("每月最多申请 " + MAX_LEAVE_PER_MONTH + " 次请假，本月已用完");
        }
    }

    private void validateDates(LeaveApply apply) {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        if (apply.getStartTime() == null) {
            throw new RuntimeException("请选择开始时间");
        }
        if (apply.getEndTime() == null) {
            throw new RuntimeException("请选择结束时间");
        }

        if (apply.getStartTime().toLocalDate().isBefore(today)) {
            throw new RuntimeException("开始时间不能早于今天");
        }
        if (apply.getEndTime().toLocalDate().isBefore(today)) {
            throw new RuntimeException("结束时间不能早于今天");
        }
        if (apply.getEndTime().isBefore(apply.getStartTime())) {
            throw new RuntimeException("结束时间不能早于开始时间");
        }
    }

    @Override
    public void edit(LeaveApply leaveApply) {
        LeaveApply before = leaveApplyMapper.selectById(leaveApply.getId());
        if (before == null) {
            throw new RuntimeException("请假申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        leaveApply.setUserId(before.getUserId());
        leaveApply.setAuditStatus(before.getAuditStatus());
        leaveApply.setAuditLevel(before.getAuditLevel());
        leaveApply.setCurrentNodeId(before.getCurrentNodeId());
        leaveApply.setCurrentAuditorId(before.getCurrentAuditorId());
        leaveApplyMapper.update(leaveApply);
        triggerRecalcIfStatusChanged(before, leaveApply);
    }

    @Override
    public LeaveApply getById(Integer id) {
        return leaveApplyMapper.selectById(id);
    }

    @Override
    public List<LeaveApply> getMine(Integer userId) {
        return leaveApplyMapper.selectAll().stream()
                .filter(l -> userId != null && userId.equals(l.getUserId()))
                .toList();
    }

    @Override
    public List<LeaveApply> getAll() {
        return leaveApplyMapper.selectAll();
    }

    @Override
    public void updateAuditStatus(Integer id, String status, Integer currentAuditorId) {
        LeaveApply before = leaveApplyMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("请假申请不存在");
        }
        LeaveApply update = new LeaveApply();
        update.setId(id);
        update.setAuditStatus(status);
        update.setCurrentAuditorId(currentAuditorId);
        update.setUpdateTime(LocalDateTime.now());
        leaveApplyMapper.update(update);
        LeaveApply after = new LeaveApply();
        after.setAuditStatus(status);
        triggerRecalcIfStatusChanged(before, after);
    }

    private void triggerRecalcIfStatusChanged(LeaveApply before, LeaveApply after) {
        if (before == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Integer uid = before.getUserId();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Integer userId, LocalDateTime start, LocalDateTime end) {
        if (userId == null || start == null || end == null) return;
        LocalDate d1 = start.toLocalDate();
        LocalDate d2 = end.toLocalDate();
        for (LocalDate d = d1; !d.isAfter(d2); d = d.plusDays(1)) {
            try {
                attendanceService.recalcForUserAndDate(userId.longValue(), d);
            } catch (Exception ignored) {
            }
        }
    }
}