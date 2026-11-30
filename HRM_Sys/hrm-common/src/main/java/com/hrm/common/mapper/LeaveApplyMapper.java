package com.hrm.common.mapper;


import com.hrm.common.entity.LeaveApply;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

public interface LeaveApplyMapper {
    void update(LeaveApply leaveApply);

    List<LeaveApply> selectAll();

    void insert(LeaveApply leaveApply);

    void deleteById(@Param("id") Integer id);

    LeaveApply selectApprovedByUserAndDate(Long userId, Date from);

}