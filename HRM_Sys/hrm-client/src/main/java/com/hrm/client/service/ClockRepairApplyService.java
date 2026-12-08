package com.hrm.client.service;

import com.hrm.common.entity.ClockRepairApply;

import java.util.List;

public interface ClockRepairApplyService {
    void add(ClockRepairApply clockRepairApply);

    void edit(ClockRepairApply clockRepairApply);

    ClockRepairApply getById(Long id);

    List<ClockRepairApply> getMine(Long userId);

    List<ClockRepairApply> getAll();

    void updateAuditStatus(Long id, String auditStatus, Long auditorId);

    void transfer(Long id, Long fromAuditorId, Long toAuditorId);

    void cancel(Long id);
}