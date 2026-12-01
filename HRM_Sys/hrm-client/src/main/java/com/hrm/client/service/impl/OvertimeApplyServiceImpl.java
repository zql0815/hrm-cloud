package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.client.service.OvertimeApplyService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class OvertimeApplyServiceImpl implements OvertimeApplyService {
    private final OvertimeApplyMapper overtimeApplyMapper;
    private final AttendanceService attendanceService;

    public OvertimeApplyServiceImpl(OvertimeApplyMapper overtimeApplyMapper,
                                    AttendanceService attendanceService) {
        this.overtimeApplyMapper = overtimeApplyMapper;
        this.attendanceService = attendanceService;
    }

    @Override
    public void add(OvertimeApply overtimeApply) {
        overtimeApplyMapper.insert(overtimeApply);
    }

    @Override
    public void edit(OvertimeApply overtimeApply) {
        OvertimeApply before = overtimeApplyMapper.selectById(overtimeApply.getId());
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
        overtimeApplyMapper.deleteById(id);
        if (before != null && "approved".equalsIgnoreCase(before.getAuditStatus())) {
            recalcRange(before.getUserId(), before.getStartTime(), before.getEndTime());
        }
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
}