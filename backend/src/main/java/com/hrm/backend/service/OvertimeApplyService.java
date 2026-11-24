package com.hrm.backend.service;

import com.hrm.backend.entity.OvertimeApply;

import java.util.List;

public interface OvertimeApplyService {
    void add(OvertimeApply overtimeApply);

    void edit(OvertimeApply overtimeApply);

    OvertimeApply getById(Integer id);

    List<OvertimeApply> getAll();

    void deleteById(Integer id);

    List<OvertimeApply> getMine(Integer userId);
}