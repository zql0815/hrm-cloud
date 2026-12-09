package com.hrm.client.service;

import com.hrm.common.entity.LeaveApply;

import java.util.List;

public interface LeaveApplyService {
    void add(LeaveApply leaveApply);

    void edit(LeaveApply leaveApply);

    LeaveApply getById(Integer id);

    List<LeaveApply> getMine(Integer applyUserId);

    List<LeaveApply> getAll();

    void updateAuditStatus(Integer id, String status, String rejectReason, Integer auditorId);

    void cancel(Integer id);

    void updateCert(Integer id, String medicalCertUrl);
}