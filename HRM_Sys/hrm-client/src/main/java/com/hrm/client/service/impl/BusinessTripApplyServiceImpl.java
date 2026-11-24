package com.hrm.client.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.BusinessTripApplyMapper;
import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.utils.AssertUtil;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BusinessTripApplyServiceImpl implements BusinessTripApplyService {
    private final BusinessTripApplyMapper businessTripApplyMapper;

    public BusinessTripApplyServiceImpl(BusinessTripApplyMapper businessTripApplyMapper) {
        this.businessTripApplyMapper = businessTripApplyMapper;
    }

    @Override
    public void remove(Long id) {
        BusinessTripApply businessTripApply = businessTripApplyMapper.selectById(id);

        businessTripApplyMapper.deleteById(id);
    }

    @Override
    public void edit(BusinessTripApply businessTripApply) {
        BusinessTripApply dbBusinessTripApply = businessTripApplyMapper.selectById(businessTripApply.getId());


        businessTripApplyMapper.update(businessTripApply);
    }

    @Override
    public BusinessTripApply getById(Long id) {
        return null;
    }

    @Override
    public PageInfo<BusinessTripApply> page(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<BusinessTripApply> businessTripApplies = businessTripApplyMapper.selectAll();
        PageInfo<BusinessTripApply> pageInfo = new PageInfo<>(businessTripApplies);
        return pageInfo;
    }

    @Override
    public int insertBatch(List<BusinessTripApply> businessTripApplies) {
        return 0;
    }
}
