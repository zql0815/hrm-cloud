package com.hrm.admin.controller;

import com.hrm.admin.service.SysRoleService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;
import com.hrm.common.utils.JwtTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/role")
public class SysRoleController {

    private final SysRoleService sysRoleService;
    private final JwtTemplate jwtTemplate;

    public SysRoleController(SysRoleService sysRoleService, JwtTemplate jwtTemplate) {
        this.sysRoleService = sysRoleService;
        this.jwtTemplate = jwtTemplate;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysRole>> listRoles() {
        return ResponseResult.success(sysRoleService.listRoles());
    }

    @GetMapping("/myMenuTree")
    public ResponseResult<List<SysMenu>> myMenuTree(HttpServletRequest request) {
        String token = request.getHeader("token");
        Map<String, Object> payload = jwtTemplate.parseToken(token);
        Object userIdObj = payload.get(GlobalConstant.USER_ID);
        Long userId = Long.valueOf(userIdObj.toString());
        return ResponseResult.success(sysRoleService.getMenuTreeByUserId(userId));
    }
}