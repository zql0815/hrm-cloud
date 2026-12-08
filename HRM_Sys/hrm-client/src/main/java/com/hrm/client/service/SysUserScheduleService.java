package com.hrm.client.service;

import com.hrm.common.entity.SysUserSchedule;

import java.time.LocalDate;

public interface SysUserScheduleService {

    void add(SysUserSchedule sysUserSchedule);

    SysUserSchedule selectByUserAndDate(Integer userId, LocalDate date);
}