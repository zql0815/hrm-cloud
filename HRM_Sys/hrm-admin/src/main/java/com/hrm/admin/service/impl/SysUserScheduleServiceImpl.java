package com.hrm.admin.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysUserScheduleService;
import com.hrm.common.dto.BatchScheduleDTO;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.mapper.SysScheduleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserScheduleMapper;
import com.hrm.common.utils.AssertUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class SysUserScheduleServiceImpl implements SysUserScheduleService {

    private final SysUserScheduleMapper sysUserScheduleMapper;
    private final SysScheduleMapper sysScheduleMapper;
    private final SysUserMapper sysUserMapper;

    public SysUserScheduleServiceImpl(SysUserScheduleMapper sysUserScheduleMapper,
                                      SysScheduleMapper sysScheduleMapper,
                                      SysUserMapper sysUserMapper) {
        this.sysUserScheduleMapper = sysUserScheduleMapper;
        this.sysScheduleMapper = sysScheduleMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public PageInfo<SysUserSchedule> pageUserSchedules(int pageNum, int pageSize,
                                                       Integer userId, Long deptId, Long scheduleId) {
        PageHelper.startPage(pageNum, pageSize);
        List<SysUserSchedule> list = sysUserScheduleMapper.selectList(userId, deptId, scheduleId);
        return new PageInfo<>(list);
    }

    @Override
    public List<SysUserSchedule> listByUserId(Integer userId) {
        AssertUtil.throwTf(userId == null, ErrorCodeEnum.PARAM_ERROR);
        return sysUserScheduleMapper.selectByUserId(userId);
    }

    @Override
    public List<SysUserSchedule> selectByUserAndDateRange(Integer userId, LocalDate startDate, LocalDate endDate) {
        AssertUtil.throwTf(userId == null, ErrorCodeEnum.PARAM_ERROR);
        AssertUtil.throwTf(startDate == null || endDate == null, ErrorCodeEnum.PARAM_ERROR);
        return sysUserScheduleMapper.selectByUserAndDateRange(userId, startDate, endDate);
    }

    @Override
    public SysUserSchedule getById(Long id) {
        SysUserSchedule record = sysUserScheduleMapper.selectById(id);
        AssertUtil.throwTf(record == null, ErrorCodeEnum.USER_SCHEDULE_NOT_FOUND);
        return record;
    }

    @Override
    @Transactional
    public void add(SysUserSchedule sysUserSchedule) {
        validateAndCheckConflict(sysUserSchedule, null);
        sysUserScheduleMapper.insert(sysUserSchedule);
    }

    @Override
    @Transactional
    public void batchAdd(BatchScheduleDTO dto) {
        AssertUtil.throwTf(dto.getScheduleId() == null, ErrorCodeEnum.PARAM_ERROR, "排班模板不能为空");
        AssertUtil.throwTf(dto.getEffectiveDate() == null, ErrorCodeEnum.PARAM_ERROR, "生效日期不能为空");

        SysSchedule schedule = sysScheduleMapper.selectById(dto.getScheduleId());
        AssertUtil.throwTf(schedule == null, ErrorCodeEnum.SCHEDULE_NOT_FOUND);

        List<Integer> userIds = resolveUserIds(dto);
        AssertUtil.throwTf(userIds.isEmpty(), ErrorCodeEnum.PARAM_ERROR, "未指定任何用户");

        LocalDate effectiveDate = dto.getEffectiveDate();
        LocalDate expireDate = dto.getExpireDate() != null ? dto.getExpireDate() : LocalDate.of(2099, 12, 31);

        for (Integer userId : userIds) {
            SysUserSchedule conflict = sysUserScheduleMapper.selectConflictByUserAndRange(
                    userId, effectiveDate, expireDate, null);
            AssertUtil.throwTf(conflict != null, ErrorCodeEnum.USER_SCHEDULE_CONFLICT,
                    "用户ID:" + userId + " 在该时间段已有排班，冲突记录ID:" + conflict.getId());
        }

        List<SysUserSchedule> records = new ArrayList<>();
        for (Integer userId : userIds) {
            SysUserSchedule record = new SysUserSchedule();
            record.setUserId(userId);
            record.setScheduleId(dto.getScheduleId());
            record.setEffectiveDate(dto.getEffectiveDate());
            record.setExpireDate(dto.getExpireDate());
            records.add(record);
        }

        sysUserScheduleMapper.batchInsert(records);
    }

    @Override
    @Transactional
    public void update(SysUserSchedule sysUserSchedule) {
        AssertUtil.throwTf(sysUserSchedule.getId() == null, ErrorCodeEnum.PARAM_ERROR);

        SysUserSchedule exist = sysUserScheduleMapper.selectById(sysUserSchedule.getId());
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.USER_SCHEDULE_NOT_FOUND);

        LocalDate checkEffective = sysUserSchedule.getEffectiveDate() != null
                ? sysUserSchedule.getEffectiveDate() : exist.getEffectiveDate();
        LocalDate checkExpire = sysUserSchedule.getExpireDate() != null
                ? sysUserSchedule.getExpireDate() : exist.getExpireDate();
        Long checkScheduleId = sysUserSchedule.getScheduleId() != null
                ? sysUserSchedule.getScheduleId() : exist.getScheduleId();

        if (checkScheduleId != null) {
            SysSchedule schedule = sysScheduleMapper.selectById(checkScheduleId);
            AssertUtil.throwTf(schedule == null, ErrorCodeEnum.SCHEDULE_NOT_FOUND);
        }

        LocalDate safeExpire = checkExpire != null ? checkExpire : LocalDate.of(2099, 12, 31);
        SysUserSchedule conflict = sysUserScheduleMapper.selectConflictByUserAndRange(
                exist.getUserId(), checkEffective, safeExpire, sysUserSchedule.getId());
        AssertUtil.throwTf(conflict != null, ErrorCodeEnum.USER_SCHEDULE_CONFLICT,
                "该时间段与已有排班冲突，冲突记录ID:" + conflict.getId());

        sysUserScheduleMapper.update(sysUserSchedule);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysUserSchedule exist = sysUserScheduleMapper.selectById(id);
        AssertUtil.throwTf(exist == null, ErrorCodeEnum.USER_SCHEDULE_NOT_FOUND);
        sysUserScheduleMapper.softDeleteById(id);
    }

    private void validateAndCheckConflict(SysUserSchedule sysUserSchedule, Long excludeId) {
        AssertUtil.throwTf(sysUserSchedule.getUserId() == null, ErrorCodeEnum.PARAM_ERROR, "用户ID不能为空");
        AssertUtil.throwTf(sysUserSchedule.getScheduleId() == null, ErrorCodeEnum.PARAM_ERROR, "排班模板不能为空");
        AssertUtil.throwTf(sysUserSchedule.getEffectiveDate() == null, ErrorCodeEnum.PARAM_ERROR, "生效日期不能为空");

        SysSchedule schedule = sysScheduleMapper.selectById(sysUserSchedule.getScheduleId());
        AssertUtil.throwTf(schedule == null, ErrorCodeEnum.SCHEDULE_NOT_FOUND);

        LocalDate expire = sysUserSchedule.getExpireDate() != null
                ? sysUserSchedule.getExpireDate() : LocalDate.of(2099, 12, 31);

        SysUserSchedule conflict = sysUserScheduleMapper.selectConflictByUserAndRange(
                sysUserSchedule.getUserId(), sysUserSchedule.getEffectiveDate(), expire, excludeId);
        AssertUtil.throwTf(conflict != null, ErrorCodeEnum.USER_SCHEDULE_CONFLICT,
                "该时间段与已有排班冲突，冲突记录ID:" + conflict.getId());
    }

    private List<Integer> resolveUserIds(BatchScheduleDTO dto) {
        List<Integer> result = new ArrayList<>();

        if (dto.getUserIds() != null && !dto.getUserIds().isEmpty()) {
            result.addAll(dto.getUserIds());
        }

        if (dto.getDeptId() != null) {
            List<SysUser> deptUsers = sysUserMapper.selectList(null, null, null, null, null, dto.getDeptId(), null, null);
            for (SysUser u : deptUsers) {
                if (!result.contains(u.getId())) {
                    result.add(u.getId());
                }
            }
        }

        if (dto.getPostId() != null) {
            List<SysUser> postUsers = sysUserMapper.selectByPostId(dto.getPostId());
            for (SysUser u : postUsers) {
                if (!result.contains(u.getId())) {
                    result.add(u.getId());
                }
            }
        }

        return result;
    }
}