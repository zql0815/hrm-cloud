package com.hrm.admin.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.entity.SysSchedule;

import java.util.List;

public interface SysScheduleService {

    PageInfo<SysSchedule> pageSchedules(int pageNum, int pageSize, String scheduleName);

    List<SysSchedule> listSchedules();

    SysSchedule getById(Long id);

    void add(SysSchedule schedule);

    void update(SysSchedule schedule);

    void delete(Long id);
}