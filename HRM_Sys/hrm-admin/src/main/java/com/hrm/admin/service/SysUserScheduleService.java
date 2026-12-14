package com.hrm.admin.service;

import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.BatchScheduleDTO;
import com.hrm.common.dto.DeptScheduleDTO;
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

    /**
     * 部门级排班：一次给整个部门的员工设置同一个班次区间（或清空该区间）。
     * 内部会按人把原有重叠加的记录拆开，不会留冲突。
     */
    void applyDeptRange(DeptScheduleDTO dto);

    void update(SysUserSchedule sysUserSchedule);

    void delete(Long id);
}