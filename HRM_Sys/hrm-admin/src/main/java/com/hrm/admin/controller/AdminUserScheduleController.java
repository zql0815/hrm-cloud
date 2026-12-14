package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysUserScheduleService;
import com.hrm.common.dto.BatchScheduleDTO;
import com.hrm.common.dto.DeptScheduleDTO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUserSchedule;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/userSchedule")
public class AdminUserScheduleController {

    private final SysUserScheduleService sysUserScheduleService;

    /* 员工端门户地址：排班改完顺手通知它推 SSE，在线员工页面不用刷就能变 */
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBaseUrl;

    public AdminUserScheduleController(SysUserScheduleService sysUserScheduleService) {
        this.sysUserScheduleService = sysUserScheduleService;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUserSchedule>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "userId", required = false) Integer userId,
            @RequestParam(value = "deptId", required = false) Long deptId,
            @RequestParam(value = "scheduleId", required = false) Long scheduleId) {
        return ResponseResult.success(sysUserScheduleService.pageUserSchedules(
                pageNum, pageSize, userId, deptId, scheduleId));
    }

    @GetMapping("/user/{userId}")
    public ResponseResult<List<SysUserSchedule>> listByUserId(@PathVariable("userId") Integer userId) {
        return ResponseResult.success(sysUserScheduleService.listByUserId(userId));
    }

    @GetMapping("/range")
    public ResponseResult<List<SysUserSchedule>> selectByUserAndDateRange(
            @RequestParam("userId") Integer userId,
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseResult.success(sysUserScheduleService.selectByUserAndDateRange(userId, startDate, endDate));
    }

    @GetMapping("/{id}")
    public ResponseResult<SysUserSchedule> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysUserScheduleService.getById(id));
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysUserSchedule sysUserSchedule) {
        sysUserScheduleService.add(sysUserSchedule);
        notifyClient();
        return ResponseResult.success(null);
    }

    @PostMapping("/batch")
    public ResponseResult<Void> batchAdd(@RequestBody BatchScheduleDTO dto) {
        sysUserScheduleService.batchAdd(dto);
        notifyClient();
        return ResponseResult.success(null);
    }

    /**
     * 部门级排班：一次给整个部门的人排同一个班次区间（或清空这几天）。
     */
    @PostMapping("/dept")
    public ResponseResult<Void> applyDeptRange(@RequestBody DeptScheduleDTO dto) {
        sysUserScheduleService.applyDeptRange(dto);
        notifyClient();
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult<Void> update(@RequestBody SysUserSchedule sysUserSchedule) {
        sysUserScheduleService.update(sysUserSchedule);
        notifyClient();
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysUserScheduleService.delete(id);
        notifyClient();
        return ResponseResult.success(null);
    }

    /**
     * 通知员工端门户：排班变了，让它给在线员工广播一条 SSE，页面不刷也能更新。
     * 排班不分月份，所以不带 yearMonth，门户那边收到就直接重拉日历+排班。
     * 门户没起来或网络不通都不影响管理端保存，只打日志。
     */
    private void notifyClient() {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("source", "schedule");
            restTemplate.postForObject(clientBaseUrl + "/message/internal/calendar", body, String.class);
            System.out.println("[SCH] 已通知员工端刷新排班");
        } catch (Exception e) {
            System.out.println("[SCH] 通知员工端失败（不影响保存）: " + e.getMessage());
        }
    }
}