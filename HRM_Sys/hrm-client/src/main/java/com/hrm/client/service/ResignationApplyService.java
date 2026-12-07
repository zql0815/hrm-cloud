package com.hrm.client.service;

import com.hrm.common.entity.ResignationApply;

import java.util.List;

public interface ResignationApplyService {
    void add(ResignationApply resignationApply);

    void edit(ResignationApply resignationApply);

    ResignationApply getById(Long id);

    List<ResignationApply> getMine(Long userId);

    List<ResignationApply> getAll();

    void cancel(Long id);
}