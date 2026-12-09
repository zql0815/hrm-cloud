package com.hrm.admin.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.mapper.AttendanceClockLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/clockLog")
public class AdminClockLogController {

    @Autowired
    private AttendanceClockLogMapper attendanceClockLogMapper;

    @GetMapping("/list")
    public ResponseResult<PageInfo<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String clockType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        LocalDateTime start = null;
        LocalDateTime end = null;
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        if (startDate != null && !startDate.isEmpty()) {
            String s = startDate.length() <= 10 ? startDate + " 00:00:00" : startDate;
            start = LocalDateTime.parse(s, fmt);
        }
        if (endDate != null && !endDate.isEmpty()) {
            String e = endDate.length() <= 10 ? endDate + " 23:59:59" : endDate;
            end = LocalDateTime.parse(e, fmt);
        }
        PageHelper.startPage(pageNum, pageSize);
        List<Map<String, Object>> list = attendanceClockLogMapper.selectAdminClockLogList(
                deptId, clockType, start, end, keyword);
        return ResponseResult.success(new PageInfo<>(list));
    }
}