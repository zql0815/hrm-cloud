package com.hrm.admin.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.BatchScheduleDTO;
import com.hrm.common.entity.SysUserSchedule;

import java.time.LocalDate;
import java.util.List;

public interface SysUserScheduleService {

    PageInfo<SysUserSchedule> pageUserSchedules(int pageNum, int pageSize, Integer userId, Long deptId, Long scheduleId);

    List<SysUserSchedule> listByUserId(Integer userId);

    List<SysUserSchedule> selectByUserAndDateRange(Integer userId, LocalDate startDate, LocalDate endDate);

    SysUserSchedule getById(Long id);

    void add(SysUserSchedule sysUserSchedule);

    void batchAdd(BatchScheduleDTO dto);

    void update(SysUserSchedule sysUserSchedule);

    void delete(Long id);
}