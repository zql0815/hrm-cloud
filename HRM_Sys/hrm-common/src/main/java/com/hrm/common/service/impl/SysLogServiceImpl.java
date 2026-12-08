package com.hrm.common.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.SysLogQueryDTO;
import com.hrm.common.entity.SysLog;
import com.hrm.common.mapper.SysLogMapper;
import com.hrm.common.service.SysLogService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysLogServiceImpl implements SysLogService {

    private final SysLogMapper sysLogMapper;

    public SysLogServiceImpl(SysLogMapper sysLogMapper) {
        this.sysLogMapper = sysLogMapper;
    }

    @Async
    @Override
    public void save(SysLog sysLog) {
        sysLogMapper.insert(sysLog);
    }

    @Override
    public PageInfo<SysLog> page(SysLogQueryDTO query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        List<SysLog> list = sysLogMapper.selectList(
                query.getUsername(),
                query.getOperation(),
                query.getStatus(),
                query.getIp(),
                query.getStartTime(),
                query.getEndTime());
        return new PageInfo<>(list);
    }
}