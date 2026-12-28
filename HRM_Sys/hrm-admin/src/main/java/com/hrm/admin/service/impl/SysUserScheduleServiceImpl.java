package com.hrm.admin.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysUserScheduleService;
import com.hrm.common.dto.BatchScheduleDTO;
import com.hrm.common.dto.DeptScheduleDTO;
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

    /** 长期有效的占位结束日 */
    private static final LocalDate MAX_DATE = LocalDate.of(2099, 12, 31);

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
                    "用户ID:" + userId + " 在该时间段已有排班" + (conflict != null ? "，冲突记录ID:" + conflict.getId() : ""));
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
    public void applyDeptRange(DeptScheduleDTO dto) {
        AssertUtil.throwTf(dto == null || dto.getDeptId() == null, ErrorCodeEnum.PARAM_ERROR, "请选择部门");
        AssertUtil.throwTf(dto.getEffectiveDate() == null, ErrorCodeEnum.PARAM_ERROR, "请选择实施日期");

        boolean clear = Boolean.TRUE.equals(dto.getClear());
        if (!clear) {
            AssertUtil.throwTf(dto.getScheduleId() == null, ErrorCodeEnum.PARAM_ERROR, "请选择班次");
            AssertUtil.throwTf(sysScheduleMapper.selectById(dto.getScheduleId()) == null,
                    ErrorCodeEnum.SCHEDULE_NOT_FOUND);
        }

        List<SysUser> users = sysUserMapper.selectList(null, null, null, null, null, dto.getDeptId(), null, null, null, null);
        AssertUtil.throwTf(users.isEmpty(), ErrorCodeEnum.PARAM_ERROR, "该部门下没有员工");

        LocalDate start = dto.getEffectiveDate();
        LocalDate end = dto.getExpireDate() != null ? dto.getExpireDate() : MAX_DATE;
        AssertUtil.throwTf(end.isBefore(start), ErrorCodeEnum.PARAM_ERROR, "结束日期不能早于开始日期");

        for (SysUser user : users) {
            applyUserRange(user.getId(), dto.getScheduleId(), start, end, clear);
        }
    }

    /**
     * 给某个人把 [start, end] 这段换成 scheduleId（clear=true 时表示这段不排班）。
     * 做法：找到盖住这段的那条记录，按需要拆成「前段 / 这一段 / 后段」三截写回去，
     * 保证同一个人同一天只有一条生效排班。
     */
    private void applyUserRange(Integer userId, Long scheduleId, LocalDate start, LocalDate end, boolean clear) {
        List<SysUserSchedule> overlaps = sysUserScheduleMapper.selectOverlapList(userId, start, end);
        if (overlaps.isEmpty()) {
            if (!clear) {
                sysUserScheduleMapper.insertOrRevive(userId, scheduleId, start,
                        end.isEqual(MAX_DATE) ? null : end);
            }
            return;
        }

        /* 只认最晚生效的那条作为主记录，其余历史重叠记录一并作废 */
        SysUserSchedule main = null;
        for (SysUserSchedule old : overlaps) {
            if (main == null || old.getEffectiveDate().isAfter(main.getEffectiveDate())) {
                main = old;
            }
        }

        LocalDate oldStart = main.getEffectiveDate();
        LocalDate oldEnd = main.getExpireDate() != null ? main.getExpireDate() : MAX_DATE;
        Long oldScheduleId = main.getScheduleId();
        LocalDate oldExpire = main.getExpireDate();

        /* 前段起点取所有重叠记录里最早的，避免把更早的历史覆盖范围一起抹掉 */
        LocalDate earliestStart = oldStart;
        for (SysUserSchedule old : overlaps) {
            if (old.getEffectiveDate().isBefore(earliestStart)) earliestStart = old.getEffectiveDate();
        }

        /* 主记录先作废，需要保留的前后段再按新日期重建 */
        for (SysUserSchedule old : overlaps) {
            sysUserScheduleMapper.softDeleteById(old.getId());
        }

        if (earliestStart.isBefore(start)) {
            sysUserScheduleMapper.insertOrRevive(userId, oldScheduleId, earliestStart, start.minusDays(1));
        }
        if (oldEnd.isAfter(end)) {
            sysUserScheduleMapper.insertOrRevive(userId, oldScheduleId, end.plusDays(1), oldExpire);
        }
        if (!clear) {
            sysUserScheduleMapper.insertOrRevive(userId, scheduleId, start,
                    end.isEqual(MAX_DATE) ? null : end);
        }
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
                "该时间段与已有排班冲突" + (conflict != null ? "，冲突记录ID:" + conflict.getId() : ""));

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
                "该时间段与已有排班冲突" + (conflict != null ? "，冲突记录ID:" + conflict.getId() : ""));
    }

    private List<Integer> resolveUserIds(BatchScheduleDTO dto) {
        List<Integer> result = new ArrayList<>();

        if (dto.getUserIds() != null && !dto.getUserIds().isEmpty()) {
            result.addAll(dto.getUserIds());
        }

        if (dto.getDeptId() != null) {
            List<SysUser> deptUsers = sysUserMapper.selectList(null, null, null, null, null, dto.getDeptId(), null, null, null, null);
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