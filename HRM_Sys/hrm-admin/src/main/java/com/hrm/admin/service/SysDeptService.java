package com.hrm.admin.service;

import com.hrm.common.entity.SysDept;

import java.util.List;

public interface SysDeptService {

    List<SysDept> list();

    List<SysDept> tree();

    SysDept getById(Long id);

    void add(SysDept dept);

    void update(SysDept dept);

    void delete(Long id);
}