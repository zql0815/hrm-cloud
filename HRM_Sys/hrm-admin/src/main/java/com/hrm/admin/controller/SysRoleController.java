package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.admin.service.SysRoleService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysMenu;
import com.hrm.common.entity.SysRole;
import com.hrm.common.mapper.SysMenuMapper;
import com.hrm.common.utils.JwtTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/role")
public class SysRoleController {

    private final SysRoleService sysRoleService;
    private final SysMenuMapper sysMenuMapper;
    private final JwtTemplate jwtTemplate;

    public SysRoleController(SysRoleService sysRoleService,
                             SysMenuMapper sysMenuMapper,
                             JwtTemplate jwtTemplate) {
        this.sysRoleService = sysRoleService;
        this.sysMenuMapper = sysMenuMapper;
        this.jwtTemplate = jwtTemplate;
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysRole>> list(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "roleName", required = false) String roleName,
            @RequestParam(value = "roleKey", required = false) String roleKey,
            @RequestParam(value = "status", required = false) Integer status) {
        return ResponseResult.success(sysRoleService.pageRoles(pageNum, pageSize, roleName, roleKey, status));
    }

    @GetMapping("/all")
    public ResponseResult<List<SysRole>> all() {
        return ResponseResult.success(sysRoleService.listRoles());
    }

    @GetMapping("/{id}")
    public ResponseResult<SysRole> getById(@PathVariable("id") Long id) {
        return ResponseResult.success(sysRoleService.getById(id));
    }

    @PostMapping
    public ResponseResult add(@RequestBody SysRole sysRole) {
        sysRoleService.add(sysRole);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult update(@RequestBody SysRole sysRole) {
        sysRoleService.update(sysRole);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult delete(@PathVariable("id") Long id) {
        sysRoleService.delete(id);
        return ResponseResult.success(null);
    }

    @GetMapping("/menu")
    public ResponseResult<List<Long>> getMenuIds(@RequestParam("roleId") Long roleId) {
        return ResponseResult.success(sysRoleService.getMenuIdsByRoleId(roleId));
    }

    @PutMapping("/menu")
    public ResponseResult bindMenu(@RequestBody Map<String, Object> params) {
        Long roleId = Long.valueOf(params.get("roleId").toString());
        @SuppressWarnings("unchecked")
        List<Integer> menuIdsRaw = (List<Integer>) params.get("menuIds");
        List<Long> menuIds = menuIdsRaw.stream().map(Long::valueOf).toList();
        sysRoleService.bindMenu(roleId, menuIds);
        return ResponseResult.success(null);
    }

    @GetMapping("/myMenuTree")
    public ResponseResult<List<SysMenu>> myMenuTree(HttpServletRequest request) {
        String token = request.getHeader("token");
        Map<String, Object> payload = jwtTemplate.parseToken(token);
        Object userIdObj = payload.get(GlobalConstant.USER_ID);
        Long userId = Long.valueOf(userIdObj.toString());
        return ResponseResult.success(sysRoleService.getMenuTreeByUserId(userId));
    }

    @GetMapping("/debugAllMenus")
    public ResponseResult<List<SysMenu>> debugAllMenus() {
        return ResponseResult.success(sysMenuMapper.selectAll());
    }
}