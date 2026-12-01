package com.hrm.client.service;

import com.hrm.common.entity.BusinessTripApply;

import java.util.List;

public interface BusinessTripApplyService {
    void remove(Long id);

    void edit(BusinessTripApply businessTripApply);

    BusinessTripApply getById(Long id);

    List<BusinessTripApply> getMine(Long userId);

    List<BusinessTripApply> getAll();

    int insert(BusinessTripApply businessTripApply);

    void updateAuditStatus(Long id, String auditStatus, Long auditorId);

    void update(BusinessTripApply businessTripApply);
}