package com.hrm.client.service;

import com.hrm.common.entity.OvertimeApply;

import java.util.List;

public interface OvertimeApplyService {
    void add(OvertimeApply overtimeApply);

    void edit(OvertimeApply overtimeApply);

    OvertimeApply getById(Integer id);

    List<OvertimeApply> getAll();

    void deleteById(Integer id);

    List<OvertimeApply> getMine(Integer userId);
}