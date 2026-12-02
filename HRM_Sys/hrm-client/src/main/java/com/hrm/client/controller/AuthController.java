package com.hrm.client.controller;

import com.hrm.client.service.EmailCodeService;
import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.LoginDTO;
import com.hrm.common.dto.LoginVO;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysUser;
import com.hrm.common.utils.AssertUtil;
import com.hrm.common.exception.ErrorCodeEnum;
import com.hrm.common.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "登录", description = "客户端登录 / 退出 / 注册")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final SysUserService sysUserService;
    private final EmailCodeService emailCodeService;

    public AuthController(SysUserService sysUserService, EmailCodeService emailCodeService) {
        this.sysUserService = sysUserService;
        this.emailCodeService = emailCodeService;
    }

    @Operation(summary = "重置密码")
    @PostMapping("/resetPassword")
    public ResponseResult<Void> resetPassword(@RequestBody Map<String, String> body) {
        String email       = body.get("email");
        String emailCode   = body.get("emailCode");
        String newPassword = body.get("newPassword");

        // 参数校验
        AssertUtil.throwTf(email == null || !email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$"),
                ErrorCodeEnum.PARAM_ERROR, "邮箱格式不正确");
        AssertUtil.throwTf(newPassword == null || newPassword.length() < 6,
                ErrorCodeEnum.PARAM_ERROR, "新密码至少6位");
        AssertUtil.throwTf(emailCode == null || !emailCodeService.verifyCode(email, emailCode),
                ErrorCodeEnum.PARAM_ERROR, "验证码错误或已过期");

        sysUserService.resetPassword(email, newPassword);
        return ResponseResult.success(null);
    }

    @Operation(summary = "发送重置密码验证码")
    @PostMapping("/sendResetCode")
    public ResponseResult<Void> sendResetCode(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        AssertUtil.throwTf(email == null || email.isBlank(), ErrorCodeEnum.PARAM_ERROR, "邮箱不能为空");

        // 先确认这个邮箱对应的用户存在
        SysUser user = sysUserService.getByEmail(email);
        AssertUtil.throwTf(user == null, ErrorCodeEnum.USER_NOT_FOUND, "该邮箱未注册");

        emailCodeService.sendCode(email);  // 复用已有的发送逻辑
        return ResponseResult.success(null);
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public ResponseResult<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        LoginVO vo = sysUserService.login(loginDTO, GlobalConstant.CLIENT_TYPE_CLIENT);
        return ResponseResult.success(vo);
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public ResponseResult<Void> logout() {
        return ResponseResult.success(null);
    }

    @Operation(summary = "发送邮箱验证码")
    @PostMapping("/sendEmailCode")
    public ResponseResult<Void> sendEmailCode(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        AssertUtil.throwTf(email == null || email.isBlank(), ErrorCodeEnum.PARAM_ERROR, "邮箱不能为空");
        emailCodeService.sendCode(email.trim());
        return ResponseResult.success(null);
    }

    @Operation(summary = "员工注册")
    @PostMapping("/register")
    public ResponseResult<Void> register(@RequestBody Map<String, Object> body) {
        String username    = (String) body.get("username");
        String password    = (String) body.get("password");
        String realName    = (String) body.get("realName");
        String empNo       = (String) body.get("empNo");
        String email       = (String) body.get("email");
        String emailCode   = (String) body.get("emailCode");
        String idCard      = (String) body.get("idCard");
        String emergencyContact = (String) body.get("emergencyContact");
        String emergencyPhone   = (String) body.get("emergencyPhone");

        AssertUtil.throwTf(username == null || username.isBlank(), ErrorCodeEnum.PARAM_ERROR, "用户名不能为空");
        AssertUtil.throwTf(password == null || password.length() < 6, ErrorCodeEnum.PARAM_ERROR, "密码至少6位");
        AssertUtil.throwTf(email == null || !email.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.-]+$"), ErrorCodeEnum.PARAM_ERROR, "邮箱格式不正确");
        AssertUtil.throwTf(emailCode == null || !emailCodeService.verifyCode(email, emailCode), ErrorCodeEnum.PARAM_ERROR, "验证码错误或已过期");
        if (idCard != null && !idCard.isBlank()) {
            AssertUtil.throwTf(!idCard.matches("^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$"), ErrorCodeEnum.PARAM_ERROR, "身份证号格式不正确");
        }
        if (emergencyPhone != null && !emergencyPhone.isBlank()) {
            AssertUtil.throwTf(!emergencyPhone.matches("^1[3-9]\\d{9}$"), ErrorCodeEnum.PARAM_ERROR, "紧急联系人电话格式不正确");
        }

        SysUser sysUser = new SysUser();
        sysUser.setUsername(username);
        sysUser.setPassword(password);
        sysUser.setEmpNo(empNo);
        sysUser.setRealName(realName);
        sysUser.setEmail(email);
        sysUser.setIdCard(idCard);
        sysUser.setEmergencyContact(emergencyContact);
        sysUser.setEmergencyPhone(emergencyPhone);
        sysUser.setStatus(1);

        Object sexObj   = body.get("sex");
        Object phoneObj  = body.get("phone");
        Object deptObj   = body.get("deptId");
        Object postObj   = body.get("postId");
        if (sexObj   != null) sysUser.setSex(((Number) sexObj).intValue());
        if (phoneObj != null) sysUser.setPhone((String) phoneObj);
        if (deptObj  != null) sysUser.setDeptId(((Number) deptObj).longValue());
        if (postObj  != null) sysUser.setPostId(((Number) postObj).longValue());

        sysUserService.add(sysUser);
        return ResponseResult.success(null);
    }
}