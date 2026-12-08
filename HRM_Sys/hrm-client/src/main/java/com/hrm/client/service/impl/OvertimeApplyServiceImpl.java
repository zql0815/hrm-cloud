package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.OvertimeApplyService;
import com.hrm.client.service.SysUserScheduleService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.entity.ApprovalFlowNode;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.entity.SysRole;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.common.mapper.ApprovalFlowNodeMapper;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.common.mapper.SysRoleMapper;
import com.hrm.common.mapper.SysScheduleMapper;
import com.hrm.common.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class OvertimeApplyServiceImpl implements OvertimeApplyService {

    private static final String TEMPLATE_KEY = "OVERTIME";

    private final OvertimeApplyMapper overtimeApplyMapper;
    private final AttendanceService attendanceService;
    private final ApprovalFlowNodeMapper nodeMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserScheduleService userScheduleService;
    private final SysScheduleMapper scheduleMapper;

    public OvertimeApplyServiceImpl(OvertimeApplyMapper overtimeApplyMapper,
                                    AttendanceService attendanceService,
                                    ApprovalFlowNodeMapper nodeMapper,
                                    SysRoleMapper roleMapper,
                                    SysUserRoleMapper userRoleMapper,
                                    SysUserScheduleService userScheduleService,
                                    SysScheduleMapper scheduleMapper) {
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.attendanceService = attendanceService;
        this.nodeMapper = nodeMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.userScheduleService = userScheduleService;
        this.scheduleMapper = scheduleMapper;
    }

    @Override
    public void add(OvertimeApply overtimeApply) {
        if (overtimeApply.getStartTime() != null && overtimeApply.getUserId() != null) {
            LocalDate today = overtimeApply.getStartTime().toLocalDate();
            int count = overtimeApplyMapper.countActiveByUserAndDate(overtimeApply.getUserId(), today);
            if (count > 0) {
                throw new IllegalStateException("当天已存在加班申请，不可重复提交");
            }
        }
        overtimeApply.setOvertimeHours(calcOvertimeHours(overtimeApply.getStartTime(), overtimeApply.getEndTime()));
        validateOvertimeTime(overtimeApply);
        overtimeApply.setAuditStatus("PENDING");
        overtimeApply.setAuditLevel(1);

        ApprovalFlowNode firstNode = nodeMapper.selectFirstByTemplateKey(TEMPLATE_KEY);
        if (firstNode != null) {
            overtimeApply.setTemplateId(firstNode.getTemplateId() != null ? firstNode.getTemplateId().intValue() : null);
            overtimeApply.setCurrentNodeId(firstNode.getId() != null ? firstNode.getId().intValue() : null);
            Long auditorId = resolveAuditorId(firstNode);
            overtimeApply.setCurrentAuditorId(auditorId != null ? auditorId.intValue() : null);
        } else {
            overtimeApply.setCurrentAuditorId(findFallbackAuditorId());
        }

        overtimeApplyMapper.insert(overtimeApply);
    }

    private Long resolveAuditorId(ApprovalFlowNode node) {
        if (node == null) return null;
        String auditorType = node.getAuditorType();
        String auditorRef = node.getAuditorRef();

        if ("ROLE".equalsIgnoreCase(auditorType) && auditorRef != null) {
            SysRole role = roleMapper.selectByRoleKey(auditorRef);
            if (role != null && role.getId() != null) {
                List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
                if (userIds != null && !userIds.isEmpty()) {
                    return userIds.get(0);
                }
            }
        }

        if (auditorRef != null) {
            try {
                return Long.valueOf(auditorRef);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private Integer findFallbackAuditorId() {
        for (String roleKey : new String[]{
                GlobalConstant.ROLE_KEY_ADMIN,
                GlobalConstant.ROLE_KEY_HR,
                GlobalConstant.ROLE_KEY_LEADER
        }) {
            SysRole role = roleMapper.selectByRoleKey(roleKey);
            if (role != null && role.getId() != null) {
                List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
                if (userIds != null && !userIds.isEmpty()) {
                    return userIds.get(0).intValue();
                }
            }
        }
        return null;
    }

    @Override
    public void edit(OvertimeApply overtimeApply) {
        OvertimeApply before = overtimeApplyMapper.selectById(overtimeApply.getId());
        if (before == null) {
            throw new RuntimeException("加班申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        overtimeApply.setUserId(before.getUserId());
        overtimeApply.setOvertimeHours(calcOvertimeHours(overtimeApply.getStartTime(), overtimeApply.getEndTime()));
        validateOvertimeTime(overtimeApply);
        overtimeApply.setAuditStatus(before.getAuditStatus());
        overtimeApply.setAuditLevel(before.getAuditLevel());
        overtimeApply.setCurrentNodeId(before.getCurrentNodeId());
        overtimeApply.setCurrentAuditorId(before.getCurrentAuditorId());
        overtimeApplyMapper.update(overtimeApply);
        triggerRecalcIfStatusChanged(before, overtimeApply);
    }

    @Override
    public OvertimeApply getById(Integer id) {
        return overtimeApplyMapper.selectById(id);
    }

    @Override
    public List<OvertimeApply> getAll() {
        return overtimeApplyMapper.selectAll();
    }

    @Override
    public void deleteById(Integer id) {
        OvertimeApply before = overtimeApplyMapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("加班申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤销");
        }
        overtimeApplyMapper.deleteById(id);
    }

    @Override
    public List<OvertimeApply> getMine(Integer userId) {
        return overtimeApplyMapper.selectByUserId(userId);
    }

    private void triggerRecalcIfStatusChanged(OvertimeApply before, OvertimeApply after) {
        if (before == null || after == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(after.getUserId(), after.getStartTime(), after.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(after.getUserId(), before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Integer userId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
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

    private void validateOvertimeTime(OvertimeApply apply) {
        if (apply.getUserId() == null || apply.getStartTime() == null) return;

        LocalDate startDate = apply.getStartTime().toLocalDate();
        LocalTime startTime = apply.getStartTime().toLocalTime();

        SysUserSchedule us = userScheduleService.selectByUserAndDate(apply.getUserId(), startDate);
        if (us == null || us.getScheduleId() == null) return;

        SysSchedule schedule = scheduleMapper.selectById(us.getScheduleId());
        if (schedule == null) return;

        LocalTime endTime = schedule.getEndTime() != null ? schedule.getEndTime() : LocalTime.of(18, 0);

        if (startTime.isBefore(endTime)) {
            throw new RuntimeException("加班开始时间应晚于下班时间（" + endTime + "）");
        }

        if (apply.getEndTime() != null && apply.getEndTime().toLocalTime().isBefore(startTime)) {
            throw new RuntimeException("加班结束时间不能早于开始时间");
        }
    }

    private BigDecimal calcOvertimeHours(java.time.LocalDateTime start, java.time.LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            return BigDecimal.ZERO;
        }
        long minutes = Duration.between(start, end).toMinutes();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 1, RoundingMode.HALF_UP);
    }
}