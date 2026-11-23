package com.hrm.backend.service.impl;

import com.hrm.backend.entity.OvertimeApply;
import com.hrm.backend.mapper.OvertimeApplyMapper;
import com.hrm.backend.service.OvertimeApplyService;
import org.springframework.stereotype.Service;

@Service
public class OvertimeApplyServiceImpl implements OvertimeApplyService {
    private final OvertimeApplyMapper overtimeApplyMapper;

    public OvertimeApplyServiceImpl(OvertimeApplyMapper overtimeApplyMapper) {
        this.overtimeApplyMapper = overtimeApplyMapper;
    }

    @Override
    public void insert(OvertimeApply overtimeApply) {
        overtimeApplyMapper.insert(overtimeApply);
    }
}