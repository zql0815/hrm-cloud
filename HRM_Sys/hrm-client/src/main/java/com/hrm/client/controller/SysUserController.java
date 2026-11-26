package com.hrm.client.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUser;
import com.hrm.common.service.SysUserService;
import com.hrm.common.utils.JwtTemplate;
import lombok.SneakyThrows;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/system/user")
public class SysUserController {

    private final SysUserService sysUserService;
    private final JwtTemplate jwtTemplate;

    public SysUserController(SysUserService sysUserService, JwtTemplate jwtTemplate) {
        this.sysUserService = sysUserService;
        this.jwtTemplate = jwtTemplate;
    }

    @PostMapping("/login")
    public ResponseResult<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        LoginVO vo = sysUserService.login(loginDTO, GlobalConstant.CLIENT_TYPE_ADMIN);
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

    @PostMapping("/add")
    public ResponseResult add(@RequestBody SysUser sysUser) {
        sysUserService.add(sysUser);
        return ResponseResult.success(null);
    }

    @PutMapping
    public ResponseResult update(@RequestBody SysUser sysUser) {
        sysUserService.update(sysUser);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{id}")
    public ResponseResult delete(@PathVariable Integer id) {
        sysUserService.softDelete(id);
        return ResponseResult.success(null);
    }

    @PostMapping("/avatar")
    @SneakyThrows
    public ResponseResult<String> updateAvatar(@RequestPart("avatar") MultipartFile avatarFile,
                                              @RequestHeader("token") String token) {
        Map<String, Object> payload = jwtTemplate.parseToken(token);
        Integer userId = Integer.valueOf(payload.get(GlobalConstant.USER_ID).toString());

        String contentType = avatarFile.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseResult.failure("请上传图片文件");
        }

        byte[] bytes = avatarFile.getBytes();
        String base64 = Base64.getEncoder().encodeToString(bytes);
        String dataUrl = "data:" + contentType + ";base64," + base64;

        sysUserService.updateAvatar(userId, dataUrl);

        return ResponseResult.success(dataUrl);
    }
}