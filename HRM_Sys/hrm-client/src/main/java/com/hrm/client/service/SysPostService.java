package com.hrm.client.service;

import com.hrm.common.entity.SysPost;

import java.util.List;

public interface SysPostService {
    List<SysPost> getAll();
    List<SysPost> getByDeptId(Long deptId);
}