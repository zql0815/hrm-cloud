package com.hrm.client.service.impl;

import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class BusinessTripApplyServiceImpl implements BusinessTripApplyService {
    private final BusinessTripApplyMapper mapper;
    private final AttendanceService attendanceService;

    public BusinessTripApplyServiceImpl(BusinessTripApplyMapper mapper,
                                       AttendanceService attendanceService) {
        this.mapper = mapper;
        this.attendanceService = attendanceService;
    }

    @Override
    public void remove(Long id) {
        BusinessTripApply before = mapper.selectById(id);
        if (before == null) {
            throw new RuntimeException("出差申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可撤销");
        }
        mapper.deleteById(id);
    }

    @Override
    public void edit(BusinessTripApply apply) {
        BusinessTripApply before = mapper.selectById(apply.getId());
        if (before == null) {
            throw new RuntimeException("出差申请不存在");
        }
        if (!"PENDING".equalsIgnoreCase(before.getAuditStatus())) {
            throw new RuntimeException("仅待审批状态可编辑");
        }
        apply.setAuditStatus(before.getAuditStatus());
        apply.setAuditLevel(before.getAuditLevel());
        apply.setCurrentNodeId(before.getCurrentNodeId());
        apply.setCurrentAuditorId(before.getCurrentAuditorId());
        mapper.update(apply);
        triggerRecalcIfStatusChanged(before, apply);
    }

    @Override
    public void update(BusinessTripApply apply) {
        edit(apply);
    }

    @Override
    public BusinessTripApply getById(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public List<BusinessTripApply> getMine(Long userId) {
        return mapper.selectAll().stream()
                .filter(a -> userId != null && userId.equals(a.getUserId()))
                .toList();
    }

    @Override
    public List<BusinessTripApply> getAll() {
        return mapper.selectAll();
    }

    @Override
    public int insert(BusinessTripApply apply) {
        return mapper.insert(apply);
    }

    @Override
    public void updateAuditStatus(Long id, String auditStatus, Long auditorId) {
        BusinessTripApply before = mapper.selectById(id);
        if (before == null) return;
        BusinessTripApply update = new BusinessTripApply();
        update.setId(id);
        update.setAuditStatus(auditStatus);
        update.setCurrentAuditorId(auditorId);
        mapper.update(update);
        BusinessTripApply after = mapper.selectById(id);
        triggerRecalcIfStatusChanged(before, after);
    }

    private void triggerRecalcIfStatusChanged(BusinessTripApply before, BusinessTripApply after) {
        if (before == null || after == null) return;
        String oldStatus = before.getAuditStatus();
        String newStatus = after.getAuditStatus();
        Long uid = after.getUserId();
        if ("approved".equalsIgnoreCase(newStatus) && !"approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, after.getStartTime(), after.getEndTime());
        } else if (!"approved".equalsIgnoreCase(newStatus) && "approved".equalsIgnoreCase(oldStatus)) {
            recalcRange(uid, before.getStartTime(), before.getEndTime());
        }
    }

    private void recalcRange(Long userId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        if (userId == null || start == null || end == null) return;
        LocalDate d1 = start.toLocalDate();
        LocalDate d2 = end.toLocalDate();
        for (LocalDate d = d1; !d.isAfter(d2); d = d.plusDays(1)) {
            try {
                attendanceService.recalcForUserAndDate(userId, d);
            } catch (Exception ignored) {
            }
        }
    }
}