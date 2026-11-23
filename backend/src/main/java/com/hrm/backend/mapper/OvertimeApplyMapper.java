package com.hrm.backend.mapper;

import com.hrm.backend.entity.OvertimeApply;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OvertimeApplyMapper {
    void insert(OvertimeApply overtimeApply);

    void update(OvertimeApply overtimeApply);
}