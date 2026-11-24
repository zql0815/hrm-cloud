package com.hrm.client.controller;

import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台（客户端）登录接口
 * <p>
 * 直接复用通用模块里的 SysUserService，账号密码校验、角色查询、token 签发都在那一处，
 * 后台模块的 /system/user/login 用的也是同一套逻辑。
 */
@Tag(name = "登录", description = "客户端登录 / 退出")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final SysUserService sysUserService;

    public AuthController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public ResponseResult<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        LoginVO vo = sysUserService.login(loginDTO.getUsername(), loginDTO.getPassword());
        return ResponseResult.success(vo);
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public ResponseResult<Void> logout() {
        // token 由前端自行清除
        return ResponseResult.success(null);
    }
}
