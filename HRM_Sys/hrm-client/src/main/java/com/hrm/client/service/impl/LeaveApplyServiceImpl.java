package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.LeaveApplyService;
import com.hrm.common.entity.LeaveApply;
import com.hrm.common.mapper.LeaveApplyMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

@Service
public class LeaveApplyServiceImpl implements LeaveApplyService {
    private final LeaveApplyMapper leaveApplyMapper;
    private final AttendanceService attendanceService;

    public LeaveApplyServiceImpl(LeaveApplyMapper leaveApplyMapper,
                                 AttendanceService attendanceService) {
        this.leaveApplyMapper = leaveApplyMapper;
        this.attendanceService = attendanceService;
    }

    @Override
    public void add(LeaveApply leaveApply) {
        leaveApplyMapper.insert(leaveApply);
    }

    @Override
    public void edit(LeaveApply leaveApply) {
        LeaveApply before = leaveApplyMapper.selectAll().stream()
                .filter(l -> l.getId().equals(leaveApply.getId())).findFirst().orElse(null);
        leaveApplyMapper.update(leaveApply);
        triggerRecalcIfStatusChanged(before, leaveApply);
    }

    @Override
    public LeaveApply getById(Integer id) {
        return leaveApplyMapper.selectAll().stream()
                .filter(l -> l.getId().equals(id)).findFirst().orElse(null);
    }

    @Override
    public List<LeaveApply> getMine(Integer applyUserId) {
        return leaveApplyMapper.selectAll().stream()
                .filter(l -> applyUserId != null && applyUserId.equals(l.getApplyUserId()))
                .toList();
    }

    @Override
    public List<LeaveApply> getAll() {
        return leaveApplyMapper.selectAll();
    }

    @Override
    public void updateAuditStatus(Integer id, String status, Integer auditorId) {
        LeaveApply before = leaveApplyMapper.selectAll().stream()
                .filter(l -> l.getId().equals(id)).findFirst().orElse(null);
        LeaveApply update = new LeaveApply();
        update.setId(id);
        update.setStatus(status);
        update.setAuditorId(auditorId);
        update.setAuditTime(new Date());
        leaveApplyMapper.update(update);
        LeaveApply after = new LeaveApply();
        after.setStatus(status);
        triggerRecalcIfStatusChanged(before, after);
    }

    private void triggerRecalcIfStatusChanged(LeaveApply before, LeaveApply after) {
        if (before == null) return;
        String oldStatus = before.getStatus();
        String newStatus = after.getStatus();
        Integer uid = before.getApplyUserId();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Integer userId, Date start, Date end) {
        if (userId == null || start == null || end == null) return;
        LocalDate d1 = start.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate d2 = end.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        for (LocalDate d = d1; !d.isAfter(d2); d = d.plusDays(1)) {
            try {
                attendanceService.recalcForUserAndDate(userId.longValue(), d);
            } catch (Exception ignored) {
            }
        }
    }
}