package com.hrm.client.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysSchedule;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysUserSchedule;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.mapper.SysScheduleMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysUserScheduleMapper;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import com.hrm.client.service.SysUserScheduleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/userSchedule")
public class SysUserScheduleController {

    private final SysUserScheduleService sysUserScheduleService;
    private final SysUserScheduleMapper sysUserScheduleMapper;
    private final SysScheduleMapper sysScheduleMapper;
    private final SysWorkCalendarMapper sysWorkCalendarMapper;
    private final SysUserMapper sysUserMapper;

    public SysUserScheduleController(SysUserScheduleService sysUserScheduleService,
                                     SysUserScheduleMapper sysUserScheduleMapper,
                                     SysScheduleMapper sysScheduleMapper,
                                     SysWorkCalendarMapper sysWorkCalendarMapper,
                                     SysUserMapper sysUserMapper) {
        this.sysUserScheduleService = sysUserScheduleService;
        this.sysUserScheduleMapper = sysUserScheduleMapper;
        this.sysScheduleMapper = sysScheduleMapper;
        this.sysWorkCalendarMapper = sysWorkCalendarMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysUserSchedule sysUserSchedule) {
        sysUserScheduleService.add(sysUserSchedule);
        return ResponseResult.success(null);
    }

    /** 按区间逐天返回班次（员工端首页/排班用） */
    @GetMapping("/week")
    public ResponseResult<List<Map<String, Object>>> week(@RequestParam Integer userId,
                                                          @RequestParam String startDate,
                                                          @RequestParam String endDate) {
        return ResponseResult.success(buildRange(userId, LocalDate.parse(startDate), LocalDate.parse(endDate)));
    }

    /** 整月班次：给员工端考勤页的月历用 */
    @GetMapping("/month")
    public ResponseResult<List<Map<String, Object>>> month(@RequestParam Integer userId,
                                                           @RequestParam String yearMonth) {
        YearMonth ym = YearMonth.parse(yearMonth);
        return ResponseResult.success(buildRange(userId, ym.atDay(1), ym.atEndOfMonth()));
    }

    /**
     * 组装区间内每一天的班次：
     * 先看工作日历（本部门优先，其次全公司）定这天到底上不上班，
     * 日历没记录的日期按自然周算（周六日休），
     * 上班日再套当天的排班记录，没有排班就标"未排班"。
     */
    private List<Map<String, Object>> buildRange(Integer userId, LocalDate start, LocalDate end) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (userId == null || start == null || end == null || start.isAfter(end)) {
            return result;
        }
        List<SysUserSchedule> schedules = sysUserScheduleMapper.selectByUserAndDateRange(userId, start, end);
        if (schedules == null) {
            schedules = new ArrayList<>();
        }
        Long deptId = resolveDeptId(userId);
        List<SysWorkCalendar> calendarList = sysWorkCalendarMapper.selectEffectiveByMonth(start, end, deptId);
        Map<String, SysWorkCalendar> calendarMap = new HashMap<>();
        if (calendarList != null) {
            for (SysWorkCalendar c : calendarList) {
                if (c != null && c.getCalendarDate() != null) {
                    calendarMap.put(c.getCalendarDate().toString(), c);
                }
            }
        }
        Map<Long, SysSchedule> scheduleCache = new HashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            Map<String, Object> day = new LinkedHashMap<>();
            day.put("date", d.toString());

            SysWorkCalendar cal = calendarMap.get(d.toString());
            boolean workday;
            String restLabel = null;
            if (cal != null) {
                int type = cal.getType() == null ? 1 : cal.getType();
                workday = (type == 1 || type == 3);
                if (!workday) {
                    restLabel = (cal.getRemark() == null || cal.getRemark().isBlank()) ? "休" : cal.getRemark();
                }
            } else {
                int dow = d.getDayOfWeek().getValue();
                workday = (dow != 6 && dow != 7);
                if (!workday) {
                    restLabel = "休";
                }
            }

            SysUserSchedule us = findSchedule(schedules, d);
            SysSchedule shift = null;
            if (us != null && us.getScheduleId() != null) {
                if (!scheduleCache.containsKey(us.getScheduleId())) {
                    scheduleCache.put(us.getScheduleId(), sysScheduleMapper.selectById(us.getScheduleId()));
                }
                shift = scheduleCache.get(us.getScheduleId());
            }

            if (!workday) {
                day.put("rest", true);
                day.put("restLabel", restLabel == null ? "休" : restLabel);
            } else if (shift == null) {
                day.put("rest", false);
                day.put("restLabel", "未排班");
            } else {
                day.put("rest", false);
                day.put("scheduleName", shift.getScheduleName());
                day.put("startTime", shift.getStartTime() == null ? null : shift.getStartTime().toString());
                day.put("endTime", shift.getEndTime() == null ? null : shift.getEndTime().toString());
            }
            result.add(day);
        }
        return result;
    }

    /** 找出覆盖某天的排班记录（起始日<=当天，且没有过期或过期日>=当天），多条取生效日最新的 */
    private SysUserSchedule findSchedule(List<SysUserSchedule> list, LocalDate date) {
        SysUserSchedule hit = null;
        for (SysUserSchedule s : list) {
            if (s == null || s.getEffectiveDate() == null || s.getEffectiveDate().isAfter(date)) {
                continue;
            }
            if (s.getExpireDate() != null && s.getExpireDate().isBefore(date)) {
                continue;
            }
            if (hit == null || s.getEffectiveDate().isAfter(hit.getEffectiveDate())) {
                hit = s;
            }
        }
        return hit;
    }

    private Long resolveDeptId(Integer userId) {
        try {
            SysUser user = sysUserMapper.selectById(userId);
            if (user != null && user.getDeptId() != null) {
                return user.getDeptId();
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }
}
