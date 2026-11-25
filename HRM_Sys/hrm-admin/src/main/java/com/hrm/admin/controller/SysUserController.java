package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUser;
import com.hrm.common.service.SysUserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/user")
public class SysUserController {

    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @PostMapping("/login")
    public ResponseResult<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        LoginVO vo = sysUserService.login(loginDTO.getUsername(), loginDTO.getPassword(), GlobalConstant.CLIENT_TYPE_ADMIN);
        return ResponseResult.success(vo);
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUser>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String realName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Integer status) {
        PageInfo<SysUser> pageInfo = sysUserService.page(pageNum, pageSize, username, realName, phone, status);
        return ResponseResult.success(pageInfo);
    }

    @GetMapping("/{id}")
    public ResponseResult<SysUser> getById(@PathVariable Integer id) {
        return ResponseResult.success(sysUserService.getById(id));
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody SysUser sysUser) {
        sysUserService.add(sysUser);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult<Void> update(@RequestBody SysUser sysUser) {
        sysUserService.update(sysUser);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult<Void> delete(@PathVariable Integer id) {
        sysUserService.softDelete(id);
        return ResponseResult.success(null);
    }
}