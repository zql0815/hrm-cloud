package com.hrm.admin.controller;

import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.RegularApply;
import com.hrm.common.mapper.RegularApplyMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/regular")
public class AdminRegularApplyController {

    private final RegularApplyMapper mapper;

    public AdminRegularApplyController(RegularApplyMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public ResponseResult<List<RegularApply>> list() {
        return ResponseResult.success(mapper.selectAll());
    }

    @GetMapping("/{id}")
    public ResponseResult<RegularApply> getById(@PathVariable Long id) {
        return ResponseResult.success(mapper.selectById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Long id) {
        RegularApply before = mapper.selectById(id);
        if (before == null) {
            return ResponseResult.failure("400", "转正申请不存在");
        }
        mapper.deleteById(id);
        return ResponseResult.success(null);
    }
}
