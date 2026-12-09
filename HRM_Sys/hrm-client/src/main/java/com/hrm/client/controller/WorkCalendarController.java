package com.hrm.client.controller;

import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.entity.SysWorkCalendarPublish;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import com.hrm.common.mapper.SysWorkCalendarPublishMapper;
import com.hrm.common.utils.JwtTemplate;
import com.hrm.common.utils.WorkCalendarSnapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/workCalendar")
public class WorkCalendarController {

    private final SysWorkCalendarMapper sysWorkCalendarMapper;
    private final SysWorkCalendarPublishMapper sysWorkCalendarPublishMapper;
    private final SysUserMapper sysUserMapper;
    private final JwtTemplate jwtTemplate;

    public WorkCalendarController(SysWorkCalendarMapper sysWorkCalendarMapper,
                                  SysWorkCalendarPublishMapper sysWorkCalendarPublishMapper,
                                  SysUserMapper sysUserMapper,
                                  JwtTemplate jwtTemplate) {
        this.sysWorkCalendarMapper = sysWorkCalendarMapper;
        this.sysWorkCalendarPublishMapper = sysWorkCalendarPublishMapper;
        this.sysUserMapper = sysUserMapper;
        this.jwtTemplate = jwtTemplate;
    }

    /**
     * 员工端只读"已发布"的排班：
     * 1. 优先取本部门本月的发布快照；
     * 2. 本部门没发布过则取全公司快照；
     * 3. 都没有（历史数据/还没发布过）再回落到原始日历表，保证老数据照常显示。
     */
    @GetMapping("/month")
    public ResponseResult<List<SysWorkCalendar>> month(@RequestParam String yearMonth,
                                                       @RequestHeader(value = "token", required = false) String token) {
        YearMonth ym = YearMonth.parse(yearMonth);
        Long deptId = resolveDeptId(token);
        String month = ym.toString();

        SysWorkCalendarPublish publish = sysWorkCalendarPublishMapper.selectByMonthAndDept(month, deptId);
        if (publish == null && deptId != null && deptId != 0L) {
            publish = sysWorkCalendarPublishMapper.selectByMonthAndDept(month, 0L);
        }
        if (publish != null && publish.getSnapshot() != null && !publish.getSnapshot().isBlank()) {
            return ResponseResult.success(WorkCalendarSnapshot.fromJson(publish.getSnapshot()));
        }

        List<SysWorkCalendar> list = sysWorkCalendarMapper.selectEffectiveByMonth(
                ym.atDay(1), ym.atEndOfMonth(), deptId);
        return ResponseResult.success(list);
    }

    private Long resolveDeptId(String token) {
        if (token == null || token.isBlank()) {
            return 0L;
        }
        try {
            Map<String, Object> payload = jwtTemplate.parseToken(token);
            Object id = payload.get(GlobalConstant.USER_ID);
            if (id == null) {
                return 0L;
            }
            SysUser user = sysUserMapper.selectById(Integer.valueOf(id.toString()));
            if (user != null && user.getDeptId() != null) {
                return user.getDeptId();
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }
}
