package com.hrm.admin.controller;

import com.hrm.admin.util.AdminDataScope;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.ClockRepairApply;
import com.hrm.common.mapper.ClockRepairApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/clock")
public class AdminClockRepairApplyController {

    private final ClockRepairApplyMapper mapper;
    private final AdminDataScope scope;

    public AdminClockRepairApplyController(ClockRepairApplyMapper mapper, AdminDataScope scope) {
        this.mapper = mapper;
        this.scope = scope;
    }

    @GetMapping("/list")
    public ResponseResult<List<ClockRepairApply>> list(@RequestHeader(value = "token", required = false) String token) {
        List<ClockRepairApply> all = mapper.selectAll();
        return ResponseResult.success(scope.filterApprovalList(token, all,
                c -> c.getUserId(),
                c -> c.getCurrentAuditorId(),
                c -> c.getAuditStatus()));
    }

    @GetMapping("/{id}")
    public ResponseResult<ClockRepairApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}