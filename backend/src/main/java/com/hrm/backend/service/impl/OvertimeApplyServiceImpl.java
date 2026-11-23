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
    public void add(OvertimeApply overtimeApply) {
        overtimeApplyMapper.insert(overtimeApply);
    }

    @Override
    public void edit(OvertimeApply overtimeApply) {
        overtimeApplyMapper.update(overtimeApply);
    }
}