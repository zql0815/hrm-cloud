package com.hrm.admin.controller;

import com.hrm.admin.util.AdminDataScope;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.OvertimeApply;
import com.hrm.common.mapper.OvertimeApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/overtime")
public class AdminOvertimeApplyController {

    private final OvertimeApplyMapper mapper;
    private final AdminDataScope scope;

    public AdminOvertimeApplyController(OvertimeApplyMapper mapper, AdminDataScope scope) {
        this.mapper = mapper;
        this.scope = scope;
    }

    @GetMapping("/list")
    public ResponseResult<List<OvertimeApply>> list(@RequestHeader(value = "token", required = false) String token) {
        List<OvertimeApply> all = mapper.selectAll();
        return ResponseResult.success(scope.filterApprovalList(token, all,
                o -> o.getUserId() != null ? o.getUserId().longValue() : null,
                o -> o.getCurrentAuditorId() != null ? o.getCurrentAuditorId().longValue() : null,
                o -> o.getAuditStatus()));
    }

    @GetMapping("/{id}")
    public ResponseResult<OvertimeApply> getById(@PathVariable Integer id) {
        return ResponseResult.success(mapper.selectById(id));
    }
}