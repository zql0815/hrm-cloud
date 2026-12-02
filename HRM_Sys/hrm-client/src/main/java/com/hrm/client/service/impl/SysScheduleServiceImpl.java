package com.hrm.client.service.impl;

import com.hrm.client.service.SysScheduleService;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.mapper.SysScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class SysScheduleServiceImpl implements SysScheduleService {

    @Autowired
    private SysScheduleMapper sysScheduleMapper;

    @Override
    public SysSchedule selectById(Long id) {
        return sysScheduleMapper.selectById(id);
    }
}