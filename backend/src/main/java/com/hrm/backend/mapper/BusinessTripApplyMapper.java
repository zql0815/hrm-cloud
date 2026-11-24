package com.hrm.backend.mapper;

import com.hrm.backend.entity.BusinessTripApply;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BusinessTripApplyMapper {

    int insert(BusinessTripApply businessTripApply);

    BusinessTripApply selectById(@Param("id") Long id);

    List<BusinessTripApply> selectAll();

    void update(BusinessTripApply businessTripApply);

    void deleteById(@Param("id") Long id);
}