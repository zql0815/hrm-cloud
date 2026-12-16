package com.hrm.client.service;

import com.hrm.common.entity.RegularApply;

import java.util.List;

public interface RegularApplyService {
    void add(RegularApply regularApply);

    void edit(RegularApply regularApply);

    RegularApply getById(Long id);

    List<RegularApply> getMine(Long userId);

    List<RegularApply> getAll();

    void cancel(Long id);
}
