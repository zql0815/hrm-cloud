package com.hrm.backend.service;

import com.github.pagehelper.PageInfo;
import com.hrm.backend.entity.BusinessTripApply;

import java.util.List;

public interface BusinessTripApplyService {
    void remove(Long id);

    void edit(BusinessTripApply businessTripApply);

    BusinessTripApply getById(Long id);

    PageInfo<BusinessTripApply> page(int pageNum, int pageSize);

    int insertBatch(List<BusinessTripApply> businessTripApplies);
}
