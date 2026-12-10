package com.hrm.common.mapper;

import com.hrm.common.entity.BusinessTripReimburse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BusinessTripReimburseMapper {

    int insert(BusinessTripReimburse reimburse);

    BusinessTripReimburse selectById(@Param("id") Long id);

    List<BusinessTripReimburse> selectAll();

    List<BusinessTripReimburse> selectByUserId(@Param("userId") Long userId);

    BusinessTripReimburse selectByTripApplyId(@Param("tripApplyId") Long tripApplyId);

    void update(BusinessTripReimburse reimburse);

    void deleteById(@Param("id") Long id);
}