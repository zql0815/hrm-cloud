package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.ClockRepairApplyService;
import com.hrm.common.entity.ClockRepairApply;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class ClockRepairApplyServiceImpl implements ClockRepairApplyService {
    private final ClockRepairApplyMapper clockRepairApplyMapper;
    private final AttendanceService attendanceService;

    public ClockRepairApplyServiceImpl(ClockRepairApplyMapper clockRepairApplyMapper,
                                       AttendanceService attendanceService) {
        this.clockRepairApplyMapper = clockRepairApplyMapper;
        this.attendanceService = attendanceService;
    }

    @Override
    public void add(ClockRepairApply clockRepairApply) {
        clockRepairApplyMapper.insert(clockRepairApply);
    }

    @Override
    public void edit(ClockRepairApply clockRepairApply) {
        ClockRepairApply before = clockRepairApplyMapper.selectById(clockRepairApply.getId());
        clockRepairApplyMapper.update(clockRepairApply);
        triggerRecalcIfStatusChanged(before, clockRepairApply);
    }

    @Override
    public ClockRepairApply getById(Long id) {
        return clockRepairApplyMapper.selectById(id);
    }

    @Override
    public List<ClockRepairApply> getMine(Long userId) {
        return clockRepairApplyMapper.selectByUserId(userId);
    }

    @Override
    public List<ClockRepairApply> getAll() {
        return clockRepairApplyMapper.selectByUserId(null);
    }

    @Override
    public void updateAuditStatus(Long id, String auditStatus, Long auditorId) {
        ClockRepairApply before = clockRepairApplyMapper.selectById(id);
        ClockRepairApply update = new ClockRepairApply();
        update.setId(id);
        update.setAuditStatus(auditStatus);
        update.setCurrentAuditorId(auditorId);
        clockRepairApplyMapper.update(update);
        ClockRepairApply after = new ClockRepairApply();
        after.setAuditStatus(auditStatus);
        triggerRecalcIfStatusChanged(before, after);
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