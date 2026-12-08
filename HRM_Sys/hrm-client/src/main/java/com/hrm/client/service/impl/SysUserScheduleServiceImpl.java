package com.hrm.client.service.impl;

import com.hrm.client.service.SysUserScheduleService;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.common.mapper.SysUserScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class SysUserScheduleServiceImpl implements SysUserScheduleService {

    @Autowired
    private SysUserScheduleMapper sysUserScheduleMapper;

    @Override
    public void add(SysUserSchedule sysUserSchedule) {
        sysUserScheduleMapper.insert(sysUserSchedule);
    }

    @Override
    public SysUserSchedule selectByUserAndDate(Integer userId, LocalDate date) {
        return sysUserScheduleMapper.selectByUserAndDate(userId, date);
    }
}