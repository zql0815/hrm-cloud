package com.hrm.client.service;

import com.hrm.common.entity.BusinessTripReimburse;

import java.util.List;

public interface BusinessTripReimburseService {

    void submit(BusinessTripReimburse reimburse);

    void edit(BusinessTripReimburse reimburse);

    BusinessTripReimburse getById(Long id);

    List<BusinessTripReimburse> getAll();

    List<BusinessTripReimburse> getMine(Long userId);

    void deleteById(Long id);

    void approve(Long id, Long auditorId, boolean forward, String remark);

    void reject(Long id, String remark);
}