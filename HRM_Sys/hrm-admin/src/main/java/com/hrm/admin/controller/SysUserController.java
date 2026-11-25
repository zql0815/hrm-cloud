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
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageInfo<SysUser> pageInfo = sysUserService.page(pageNum, pageSize);
        return ResponseResult.success(pageInfo);
    }
}