package com.hrm.client.controller;

import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import com.hrm.common.utils.JwtTemplate;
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
    private final SysUserMapper sysUserMapper;
    private final JwtTemplate jwtTemplate;

    public WorkCalendarController(SysWorkCalendarMapper sysWorkCalendarMapper,
                                  SysUserMapper sysUserMapper,
                                  JwtTemplate jwtTemplate) {
        this.sysWorkCalendarMapper = sysWorkCalendarMapper;
        this.sysUserMapper = sysUserMapper;
        this.jwtTemplate = jwtTemplate;
    }

    @GetMapping("/month")
    public ResponseResult<List<SysWorkCalendar>> month(@RequestParam String yearMonth,
                                                       @RequestHeader(value = "token", required = false) String token) {
        YearMonth ym = YearMonth.parse(yearMonth);
        Long deptId = resolveDeptId(token);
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