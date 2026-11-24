package com.hrm.backend.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.backend.dto.LoginDTO;
import com.hrm.backend.dto.LoginVO;
import com.hrm.backend.dto.ResponseResult;
import com.hrm.backend.entity.SysUser;
import com.hrm.backend.service.SysUserService;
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
        LoginVO vo = sysUserService.login(loginDTO.getUsername(), loginDTO.getPassword());
        return ResponseResult.success(vo);
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUser>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<SysUser> pageInfo = sysUserService.page(pageNum, pageSize);
        return ResponseResult.success(pageInfo);
    }
}