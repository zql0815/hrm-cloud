package com.hrm.backend.mapper;


import com.hrm.backend.entity.LeaveApply;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface LeaveApplyMapper {
    void update(LeaveApply leaveApply);

    List<LeaveApply> selectAll();

    void insert(LeaveApply leaveApply);

    void deleteById(@Param("id") Integer id);
}
