package com.hrm.client.service.impl;

import com.hrm.client.service.SysDeptService;
import com.hrm.common.entity.SysDept;
import com.hrm.common.mapper.OvertimeApplyMapper;
import com.hrm.common.mapper.SysDeptMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysDeptServiceImpl implements SysDeptService {
    private final SysDeptMapper sysDeptMapper;

    public SysDeptServiceImpl(SysDeptMapper sysDeptMapper) {
        this.sysDeptMapper = sysDeptMapper;
    }
    @Override
    public List<SysDept> getAll() {
        return sysDeptMapper.selectAll();
    }
}
