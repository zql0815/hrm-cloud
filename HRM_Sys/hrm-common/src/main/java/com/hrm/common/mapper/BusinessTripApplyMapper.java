package com.hrm.common.mapper;

import com.hrm.common.entity.BusinessTripApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface BusinessTripApplyMapper {

    int insert(BusinessTripApply businessTripApply);

    BusinessTripApply selectById(@Param("id") Long id);

    List<BusinessTripApply> selectAll();

    void update(BusinessTripApply businessTripApply);

    void deleteById(@Param("id") Long id);

    List<BusinessTripApply> selectByUserId(@Param("userId") Long userId);

    BusinessTripApply selectApprovedByUserAndDate(Long userId, LocalDate date);

    BusinessTripApply selectActiveByUserAndDate(Long userId, LocalDate date);

    List<BusinessTripApply> selectOverlapByUserAndRange(@Param("userId") Long userId,
                                                         @Param("startTime") java.time.LocalDateTime startTime,
                                                         @Param("endTime") java.time.LocalDateTime endTime,
                                                         @Param("excludeId") Long excludeId);

    List<BusinessTripApply> selectEndedButNotArchived();

}