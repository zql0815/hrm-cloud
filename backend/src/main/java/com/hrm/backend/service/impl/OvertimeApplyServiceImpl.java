package com.hrm.backend.service.impl;

import com.hrm.backend.entity.OvertimeApply;
import com.hrm.backend.mapper.OvertimeApplyMapper;
import com.hrm.backend.service.OvertimeApplyService;
import org.springframework.stereotype.Service;

import java.util.List;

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

    @Override
    public OvertimeApply getById(Integer id) {
        return overtimeApplyMapper.selectById(id);
    }

    @Override
    public List<OvertimeApply> getAll() {
        return overtimeApplyMapper.selectAll();
    }

    @Override
    public void deleteById(Integer id) {
        overtimeApplyMapper.deleteById(id);
    }

    @Override
    public List<OvertimeApply> getMine(Integer userId) {
        return overtimeApplyMapper.selectByUserId(userId);
    }
}