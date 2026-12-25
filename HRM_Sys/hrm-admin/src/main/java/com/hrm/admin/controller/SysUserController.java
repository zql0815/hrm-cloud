package com.hrm.admin.controller;

import com.github.pagehelper.PageInfo;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.dto.SysUserQueryDTO;
import com.hrm.common.entity.SysUser;
import com.hrm.common.service.SysUserService;
import com.hrm.common.service.TicketService;
import com.hrm.common.utils.JwtTemplate;
import lombok.SneakyThrows;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/user")
public class SysUserController {

    private final SysUserService sysUserService;
    private final JwtTemplate jwtTemplate;
    private final TicketService ticketService;

    public SysUserController(SysUserService sysUserService, JwtTemplate jwtTemplate, TicketService ticketService) {
        this.sysUserService = sysUserService;
        this.jwtTemplate = jwtTemplate;
        this.ticketService = ticketService;
    }

    @PostMapping("/login")
    public ResponseResult<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        LoginVO vo = sysUserService.login(loginDTO, GlobalConstant.CLIENT_TYPE_ADMIN);
        vo.setTicket(ticketService.issueTicket(vo));
        return ResponseResult.success(vo);
    }

    /**
     * 凭一次性票据换取登录信息（用于跨端口免二次登录），票据取出后立即作废
     */
    @GetMapping("/ticket")
    public ResponseResult<LoginVO> consumeTicket(@RequestParam("ticket") String ticket) {
        LoginVO vo = ticketService.consumeTicket(ticket);
        if (vo == null) {
            return ResponseResult.failure(ErrorCodeEnum.ROLE_DENIED.getCode(), "登录已失效，请重新登录");
        }
        // 票据不含原始 token，这里按账号信息重新签发一份正式登录 token
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("userId", vo.getUserId());
        payload.put("username", vo.getUsername());
        payload.put("roleKey", vo.getRoleKey());
        payload.put("clientType", GlobalConstant.CLIENT_TYPE_ADMIN);
        String token = jwtTemplate.createTokenBySeconds(payload, 24 * 3600);
        vo.setToken(token);
        return ResponseResult.success(vo);
    }

    @GetMapping("/list")
    public ResponseResult<PageInfo<SysUser>> list(SysUserQueryDTO query,
                                                  @RequestHeader(value = "token", required = false) String token) {
        applyViewerScope(query, token);
        return ResponseResult.success(sysUserService.page(query));
    }

    /** 只返回 id + 姓名，供审批等页面把 id 显示成人名；不做角色收窄，避免审批人被误显示 */
    @GetMapping("/brief")
    public ResponseResult<List<SysUser>> brief() {
        return ResponseResult.success(sysUserService.listBrief());
    }

    /** 按当前登录账号的角色收窄可见范围：看不到自己，也看不到等级不低于自己的账号 */
    private void applyViewerScope(SysUserQueryDTO query, String token) {
        query.setExcludeUserId(null);
        query.setHideRoleKeys(null);
        if (token == null || token.trim().isEmpty()) {
            return;
        }
        Map<String, Object> payload;
        try {
            payload = jwtTemplate.parseToken(token);
        } catch (Exception e) {
            return;
        }
        Object userId = payload.get("userId");
        if (userId != null) {
            query.setExcludeUserId(Integer.valueOf(userId.toString()));
        }
        String roleKey = payload.get("roleKey") == null ? "" : payload.get("roleKey").toString().toUpperCase();
        List<String> hide = new ArrayList<>();
        // admin 看不到 admin；hr 看不到 admin 和 hr；leader 看不到 admin、hr 和 leader
        if (roleKey.contains("ADMIN")) {
            hide.add("ADMIN");
        } else if (roleKey.contains("HR")) {
            hide.add("ADMIN");
            hide.add("HR");
        } else if (roleKey.contains("LEADER")) {
            hide.add("ADMIN");
            hide.add("HR");
            hide.add("LEADER");
        }
        if (!hide.isEmpty()) {
            query.setHideRoleKeys(hide);
        }
    }

    @GetMapping("/{id}")
    public ResponseResult<SysUser> getById(@PathVariable("id") Integer id) {
        return ResponseResult.success(sysUserService.getById(id));
    }

    @PostMapping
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
    public ResponseResult delete(@PathVariable("id") Integer id) {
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