package com.hrm.client.service.impl;

import com.hrm.client.service.SysPostService;
import com.hrm.common.entity.SysPost;
import com.hrm.common.mapper.SysPostMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysPostServiceImpl implements SysPostService {
    private final SysPostMapper sysPostMapper;

    public SysPostServiceImpl(SysPostMapper sysPostMapper) {
        this.sysPostMapper = sysPostMapper;
    }

    @Override
    public List<SysPost> getAll() {
        return sysPostMapper.selectAll();
    }

    @Override
    public List<SysPost> getByDeptId(Long deptId) {
        return sysPostMapper.selectList(deptId, null, null);
    }
}