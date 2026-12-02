package com.hrm.admin.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.mapper.AttendanceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/attendance")
public class AdminAttendanceController {

    @Autowired
    private AttendanceMapper attendanceMapper;

    @GetMapping("/list")
    public ResponseResult<PageInfo<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        LocalDate start = startDate != null ? LocalDate.parse(startDate) : null;
        LocalDate end = endDate != null ? LocalDate.parse(endDate) : null;
        PageHelper.startPage(pageNum, pageSize);
        List<Map<String, Object>> list = attendanceMapper.selectAdminAttendanceList(
                deptId, status, start, end, keyword);
        return ResponseResult.success(new PageInfo<>(list));
    }

    @GetMapping("/summary")
    public ResponseResult<List<Map<String, Object>>> deptSummary(
            @RequestParam(required = false) Long deptId,
            @RequestParam String startDate,
            @RequestParam String endDate) {
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        List<Map<String, Object>> summary = attendanceMapper.selectDeptSummary(deptId, start, end);
        return ResponseResult.success(summary);
    }

    @GetMapping("/monthlyReport")
    public ResponseResult<List<Map<String, Object>>> monthlyReport(
            @RequestParam(required = false) Long deptId,
            @RequestParam String yearMonth,
            @RequestParam(required = false) String keyword) {
        YearMonth ym = YearMonth.parse(yearMonth);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        List<Map<String, Object>> list = attendanceMapper.selectUserMonthlyReport(deptId, start, end, keyword);
        return ResponseResult.success(list);
    }
}