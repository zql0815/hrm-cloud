package com.hrm.admin.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysScheduleService;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysScheduleMapper;
import com.hrm.common.utils.AssertUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SysScheduleServiceImpl implements SysScheduleService {

    private final SysScheduleMapper sysScheduleMapper;

    public SysScheduleServiceImpl(SysScheduleMapper sysScheduleMapper) {
        this.sysScheduleMapper = sysScheduleMapper;
    }

    @Override
    public PageInfo<SysSchedule> pageSchedules(int pageNum, int pageSize, String scheduleName) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysSchedule> list = sysScheduleMapper.selectList(scheduleName);
        return new PageInfo<>(list);
    }

    @Override
    public List<SysSchedule> listSchedules() {
        return sysScheduleMapper.selectAll();
    }

    @Override
    public SysSchedule getById(Long id) {
        SysSchedule schedule = sysScheduleMapper.selectById(id);
        AssertUtil.throwTf(schedule == null, ErrorCodeEnum.SCHEDULE_NOT_FOUND);
        return schedule;
    }

    @Override
    @Transactional
    public void add(SysSchedule schedule) {
        AssertUtil.throwTf(schedule.getScheduleName() == null || schedule.getScheduleName().isBlank(),
                ErrorCodeEnum.PARAM_ERROR, "排班名称不能为空");
        AssertUtil.throwTf(schedule.getStartTime() == null, ErrorCodeEnum.PARAM_ERROR, "上班时间不能为空");
        AssertUtil.throwTf(schedule.getEndTime() == null, ErrorCodeEnum.PARAM_ERROR, "下班时间不能为空");
        AssertUtil.throwTf(schedule.getStartTime().isAfter(schedule.getEndTime()),
                ErrorCodeEnum.PARAM_ERROR, "上班时间不能晚于下班时间");

        SysSchedule sameName = sysScheduleMapper.selectByName(schedule.getScheduleName());
        AssertUtil.throwTf(sameName != null, ErrorCodeEnum.SCHEDULE_NAME_EXISTS);

        if (schedule.getLateTolerance() == null) {
            schedule.setLateTolerance(5);
        }
        if (schedule.getEarlyTolerance() == null) {
            schedule.setEarlyTolerance(5);
        }
        if (schedule.getNeedClock() == null) {
            schedule.setNeedClock(1);
        }
        if (schedule.getClockTimes() == null) {
            schedule.setClockTimes(2);
        }

        sysScheduleMapper.insert(schedule);
    }

    @Override
    @Transactional
    public void update(SysSchedule schedule) {
        AssertUtil.throwTf(schedule.getId() == null, ErrorCodeEnum.PARAM_ERROR);

        SysSchedule exist = sysScheduleMapper.selectById(schedule.getId());
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.SCHEDULE_NOT_FOUND);

        if (schedule.getScheduleName() != null && !schedule.getScheduleName().equals(exist.getScheduleName())) {
            SysSchedule sameName = sysScheduleMapper.selectByNameExcludeSelf(
                    schedule.getScheduleName(), schedule.getId());
            AssertUtil.throwTf(sameName != null, ErrorCodeEnum.SCHEDULE_NAME_EXISTS);
        }

        if (schedule.getStartTime() != null && schedule.getEndTime() != null) {
            AssertUtil.throwTf(schedule.getStartTime().isAfter(schedule.getEndTime()),
                    ErrorCodeEnum.PARAM_ERROR, "上班时间不能晚于下班时间");
        }

        sysScheduleMapper.update(schedule);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysSchedule exist = sysScheduleMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.SCHEDULE_NOT_FOUND);

        int userCount = sysScheduleMapper.countUserScheduleByScheduleId(id);
        AssertUtil.throwTf(userCount > 0, ErrorCodeEnum.SCHEDULE_IN_USE);

        sysScheduleMapper.softDeleteById(id);
    }
}