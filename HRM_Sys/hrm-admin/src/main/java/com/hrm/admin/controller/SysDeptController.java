package com.hrm.admin.controller;

import com.hrm.admin.service.SysDeptService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.SysUserMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/system/dept")
public class SysDeptController {

    private final SysDeptService sysDeptService;
    private final SysUserMapper sysUserMapper;

    public SysDeptController(SysDeptService sysDeptService, SysUserMapper sysUserMapper) {
        this.sysDeptService = sysDeptService;
        this.sysUserMapper = sysUserMapper;
    }

    /**
     * 可选负责人：只返回管理员 / HR / 部门主管，普通员工不能当部门负责人
     */
    @GetMapping("/leaders")
    public ResponseResult<List<SysUser>> leaders() {
        return ResponseResult.success(sysUserMapper.selectLeaderCandidates());
    }

    @GetMapping("/list")
    public ResponseResult<List<SysDept>> list() {
        return ResponseResult.success(sysDeptService.list());
    }

    @GetMapping("/tree")
    public ResponseResult<List<SysDept>> tree() {
        return ResponseResult.success(sysDeptService.tree());
    }

    @GetMapping("/{id}")
    public ResponseResult<SysDept> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysDeptService.getById(id));
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysDept dept) {
        sysDeptService.add(dept);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult<Void> update(@RequestBody SysDept dept) {
        sysDeptService.update(dept);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable("id") Long id) {
        sysDeptService.delete(id);
        return ResponseResult.success(null);
    }
}