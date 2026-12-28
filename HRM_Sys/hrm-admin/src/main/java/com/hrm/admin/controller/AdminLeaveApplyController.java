package com.hrm.admin.controller;

import com.hrm.admin.util.AdminDataScope;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.LeaveApply;
import com.hrm.common.mapper.LeaveApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/leave")
public class AdminLeaveApplyController {

    private final LeaveApplyMapper mapper;
    private final AdminDataScope scope;

    public AdminLeaveApplyController(LeaveApplyMapper mapper, AdminDataScope scope) {
        this.mapper = mapper;
        this.scope = scope;
    }

    @GetMapping("/list")
    public ResponseResult<List<LeaveApply>> list(@RequestHeader(value = "token", required = false) String token) {
        List<LeaveApply> all = mapper.selectAllBrief();
        return ResponseResult.success(scope.filterApprovalList(token, all,
                l -> l.getUserId() != null ? l.getUserId().longValue() : null,
                l -> l.getCurrentAuditorId() != null ? l.getCurrentAuditorId().longValue() : null,
                l -> l.getAuditStatus()));
    }

    @GetMapping("/{id}")
    public ResponseResult<LeaveApply> getById(@PathVariable Integer id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}