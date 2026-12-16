package com.hrm.common.aspect;

import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import com.hrm.common.service.SysLogService;
import com.hrm.common.utils.JwtTemplate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Aspect
@Component
public class LogAspect {

    private static final long FAIL_DEDUP_WINDOW_MS = 30_000L;
    private static final Map<String, Long> FAIL_DEDUP = new ConcurrentHashMap<>();
    private static final long SUCCESS_DEDUP_WINDOW_MS = 3_000L;
    private static final Map<String, Long> SUCCESS_DEDUP = new ConcurrentHashMap<>();

    private final SysLogService sysLogService;
    private final JwtTemplate jwtTemplate;
    private final SysUserMapper userMapper;
    private final LeaveApplyMapper leaveMapper;
    private final OvertimeApplyMapper overtimeMapper;
    private final BusinessTripApplyMapper tripMapper;
    private final ClockRepairApplyMapper clockMapper;
    private final ResignationApplyMapper resignationMapper;

    private static final Set<String> SKIP_URLS = Set.of(
            "/system/log/list",
            "/auth/login",
            "/auth/logout",
            "/auth/register",
            "/auth/resetPassword",
            "/auth/sendResetCode",
            "/auth/sendEmailCode",
            "/system/user/login",
            "/message/internal/notify"
    );

    /**
     * 特殊接口的“人话”描述：按 URI 前缀匹配，优先级最高。
     * 目的：老板打开日志看到的是「使用 AI 助手提问」，而不是「新增stream」。
     */
    private static final String[][] URI_RULES = {
            {"/ai/chat", "使用 AI 助手提问"},
            {"/ai/session/delete", "删除 AI 对话记录"},
            {"/ai/memory", "维护 AI 记忆"},
            {"/message/readAll", "全部消息标记已读"},
            {"/message/read", "标记消息已读"},
            {"/message/send", "发送消息"},
            {"/system/log", "查询操作日志"},
            {"/file/upload", "上传文件"},
            {"/file/download", "下载文件"},
            {"/file/delete", "删除文件"}
    };

    private static final Map<String, String> ACTION_MAP = new HashMap<>();
    private static final Map<String, String> RESOURCE_MAP = new HashMap<>();
    private static final Map<String, String> APPLY_TYPE_MAP = new HashMap<>();
    static {
        ACTION_MAP.put("approve", "通过");
        ACTION_MAP.put("reject", "驳回");
        ACTION_MAP.put("login", "登录");
        ACTION_MAP.put("logout", "登出");
        ACTION_MAP.put("register", "注册");
        ACTION_MAP.put("resetPassword", "重置密码");
        ACTION_MAP.put("sendResetCode", "发送重置码");
        ACTION_MAP.put("sendEmailCode", "发送邮箱码");
        ACTION_MAP.put("upload", "上传");
        ACTION_MAP.put("download", "下载");
        ACTION_MAP.put("export", "导出");
        ACTION_MAP.put("import", "导入");
        ACTION_MAP.put("avatar", "上传头像");
        ACTION_MAP.put("menu", "分配菜单");
        ACTION_MAP.put("status", "切换状态");
        ACTION_MAP.put("apply", "提交");
        ACTION_MAP.put("reedit", "重新编辑");
        ACTION_MAP.put("audit", "审核");
        ACTION_MAP.put("cancel", "取消");
        ACTION_MAP.put("recalc", "重新计算");
        ACTION_MAP.put("recalcRange", "批量重算");
        ACTION_MAP.put("clock", "打卡");
        ACTION_MAP.put("read", "标记已读");
        ACTION_MAP.put("readAll", "全部已读");
        ACTION_MAP.put("add", "新增");

        RESOURCE_MAP.put("user", "用户");
        RESOURCE_MAP.put("role", "角色");
        RESOURCE_MAP.put("dept", "部门");
        RESOURCE_MAP.put("post", "岗位");
        RESOURCE_MAP.put("menu", "菜单");
        RESOURCE_MAP.put("file", "文件");
        RESOURCE_MAP.put("log", "日志");
        RESOURCE_MAP.put("leave", "请假");
        RESOURCE_MAP.put("overtime", "加班");
        RESOURCE_MAP.put("resignation", "离职");
        RESOURCE_MAP.put("resignationApply", "离职申请");
        RESOURCE_MAP.put("trip", "出差");
        RESOURCE_MAP.put("attendance", "考勤");
        RESOURCE_MAP.put("clock", "补卡");
        RESOURCE_MAP.put("clockRepairApply", "补卡申请");
        RESOURCE_MAP.put("approval", "审批");
        RESOURCE_MAP.put("leaveApply", "请假申请");
        RESOURCE_MAP.put("overtimeApply", "加班申请");
        RESOURCE_MAP.put("businessTripApply", "出差申请");
        RESOURCE_MAP.put("record", "记录");
        RESOURCE_MAP.put("records", "记录");
        RESOURCE_MAP.put("attendanceClockLog", "考勤打卡");
        RESOURCE_MAP.put("message", "消息");

        APPLY_TYPE_MAP.put("LEAVE", "请假");
        APPLY_TYPE_MAP.put("OVERTIME", "加班");
        APPLY_TYPE_MAP.put("TRIP", "出差");
        APPLY_TYPE_MAP.put("CLOCK_REPAIR", "补卡");
        APPLY_TYPE_MAP.put("RESIGNATION", "离职");
    }

    public LogAspect(SysLogService sysLogService, JwtTemplate jwtTemplate,
                     SysUserMapper userMapper,
                     LeaveApplyMapper leaveMapper,
                     OvertimeApplyMapper overtimeMapper,
                     BusinessTripApplyMapper tripMapper,
                     ClockRepairApplyMapper clockMapper,
                     ResignationApplyMapper resignationMapper) {
        this.sysLogService = sysLogService;
        this.jwtTemplate = jwtTemplate;
        this.userMapper = userMapper;
        this.leaveMapper = leaveMapper;
        this.overtimeMapper = overtimeMapper;
        this.tripMapper = tripMapper;
        this.clockMapper = clockMapper;
        this.resignationMapper = resignationMapper;
    }

    @Around("execution(* com.hrm..controller..*.*(..))")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return point.proceed();
        }
        HttpServletRequest request = attributes.getRequest();

        if (shouldSkip(request)) {
            return point.proceed();
        }

        long start = System.currentTimeMillis();
        SysLog sysLog = new SysLog();
        Object result;
        try {
            sysLog.setRequestUrl(request.getRequestURI());
            sysLog.setRequestMethod(request.getMethod());
            sysLog.setIp(getIp(request));
            sysLog.setRequestParam(buildRequestParam(point, request));
            resolveUserInfo(sysLog, request);
            sysLog.setOperation(resolveOperation(request, point));
            result = point.proceed();
            sysLog.setStatus(1);
        } catch (Throwable t) {
            sysLog.setStatus(0);
            sysLog.setErrorMsg(StrUtil.sub(t.getMessage(), 0, 2000));
            throw t;
        } finally {
            long cost = System.currentTimeMillis() - start;
            sysLog.setCostTime(cost);
        }
        // 日志打印和写入数据库都交给后台线程，不再占用接口的响应时间
        final SysLog logToSave = sysLog;
        CompletableFuture.runAsync(() -> {
            try {
                log.info("【操作日志】{} {} cost={}ms user={} status={}",
                        logToSave.getRequestMethod(), logToSave.getRequestUrl(), logToSave.getCostTime(),
                        logToSave.getUsername(), logToSave.getStatus());
                if (logToSave.getStatus() == 0 && isDuplicate(FAIL_DEDUP, FAIL_DEDUP_WINDOW_MS, logToSave)) {
                    log.info("【操作日志】重复失败，跳过保存: {}", logToSave.getOperation());
                    return;
                }
                if (logToSave.getStatus() == 1 && isDuplicate(SUCCESS_DEDUP, SUCCESS_DEDUP_WINDOW_MS, logToSave)) {
                    log.info("【操作日志】重复成功，跳过保存: {}", logToSave.getOperation());
                    return;
                }
                sysLogService.save(logToSave);
            } catch (Exception e) {
                log.warn("【操作日志】保存失败: {}", e.getMessage());
            }
        });
        return result;
    }

    private boolean shouldSkip(HttpServletRequest request) {
        String method = request.getMethod();
        String uri = request.getRequestURI();
        if ("GET".equalsIgnoreCase(method)) {
            return true;
        }
        if (SKIP_URLS.contains(uri)) {
            return true;
        }
        return false;
    }

    private boolean isDuplicate(Map<String, Long> cache, long windowMs, SysLog sysLog) {
        String key = (sysLog.getUserId() != null ? sysLog.getUserId() : sysLog.getUsername())
                + "|" + sysLog.getRequestUrl();
        long now = System.currentTimeMillis();
        Long last = cache.get(key);
        if (last != null && (now - last) < windowMs) {
            return true;
        }
        cache.put(key, now);
        return false;
    }

    private String getIp(HttpServletRequest request) {
        String[] headers = {"X-Forwarded-For", "Proxy-Client-IP", "WL-Proxy-Client-IP", "HTTP_CLIENT_IP", "HTTP_X_FORWARDED_FOR"};
        for (String h : headers) {
            String ip = request.getHeader(h);
            if (StrUtil.isNotBlank(ip) && !"unknown".equalsIgnoreCase(ip)) {
                return ip.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }

    private void resolveUserInfo(SysLog sysLog, HttpServletRequest request) {
        String token = request.getHeader("token");
        if (StrUtil.isBlank(token)) {
            return;
        }
        try {
            Map<String, Object> payload = jwtTemplate.parseToken(token);
            Object userId = payload.get("userId");
            Object username = payload.get("username");
            if (userId != null) sysLog.setUserId(Long.valueOf(userId.toString()));
            if (username != null) sysLog.setUsername(username.toString());
        } catch (Exception e) {
            log.debug("解析 token 失败: {}", e.getMessage());
        }
    }

    private String buildRequestParam(ProceedingJoinPoint point, HttpServletRequest request) {
        try {
            MethodSignature signature = (MethodSignature) point.getSignature();
            String[] paramNames = signature.getParameterNames();
            Object[] args = point.getArgs();
            StringBuilder sb = new StringBuilder();
            if (paramNames != null && args != null) {
                for (int i = 0; i < paramNames.length; i++) {
                    String name = paramNames[i];
                    Object value = args[i];
                    if (value == null) continue;
                    String valStr;
                    try {
                        valStr = JSONUtil.toJsonStr(value);
                    } catch (Exception e) {
                        valStr = value.toString();
                    }
                    sb.append(name).append("=").append(valStr).append("; ");
                }
            }
            return StrUtil.sub(sb.toString(), 0, 2000);
        } catch (Exception e) {
            return "";
        }
    }

    /** 资源名转中文：查不到且是英文标识时，统一叫「数据」，别让日志里冒出 stream、readByBiz 这种词 */
    private String humanResource(String key) {
        if (StrUtil.isBlank(key)) {
            return "";
        }
        String cn = RESOURCE_MAP.get(key);
        if (cn != null) {
            return cn;
        }
        return key.matches("[A-Za-z0-9_\\-]+") ? "数据" : key;
    }

    private String resolveOperation(HttpServletRequest request, ProceedingJoinPoint point) {
        String uri = request.getRequestURI();
        String method = request.getMethod();

        // 先走“人话”规则表，命中就直接用，避免拼出「新增stream」这种机器话
        for (String[] rule : URI_RULES) {
            if (uri.startsWith(rule[0])) {
                return rule[1];
            }
        }

        String lastPart = extractLastSegment(uri);
        String secondLastPart = extractSecondLastSegment(uri);

        String[] applyInfo = extractApplyInfo(point);
        String applyTypeCn = applyInfo[0];
        String applicantName = applyInfo[1];

        String specialAction = ACTION_MAP.get(lastPart);
        if (specialAction != null) {
            if (StrUtil.isNotBlank(applyTypeCn)) {
                if (StrUtil.isNotBlank(applicantName)) {
                    return specialAction + applicantName + "的" + applyTypeCn + "审批";
                }
                return specialAction + applyTypeCn + "审批";
            }
            String resource = humanResource(secondLastPart);
            String result;
            if (StrUtil.isNotBlank(resource)) {
                result = specialAction + resource;
            } else {
                result = specialAction;
            }
            if (StrUtil.isNotBlank(applicantName)) {
                return applicantName + " " + result;
            }
            return result;
        }

        String resource = humanResource(lastPart);
        String action;
        switch (method) {
            case "POST":   action = "新增"; break;
            case "PUT":    action = "修改"; break;
            case "DELETE": action = "删除"; break;
            default:       action = method;
        }
        String result = action + resource;
        if (StrUtil.isNotBlank(applicantName)) {
            return applicantName + " " + result;
        }
        return result;
    }

    private String[] extractApplyInfo(ProceedingJoinPoint point) {
        try {
            Object[] args = point.getArgs();
            if (args == null) return new String[]{"", ""};
            for (Object arg : args) {
                if (arg instanceof Map) {
                    Map<?, ?> map = (Map<?, ?>) arg;
                    Object applyType = map.get("applyType");
                    if (applyType != null) {
                        String key = applyType.toString().toUpperCase();
                        String cn = APPLY_TYPE_MAP.getOrDefault(key, applyType.toString());
                        Object applyId = map.get("applyId");
                        String applicantName = resolveApplicantName(key, applyId);
                        return new String[]{cn, applicantName};
                    }
                } else if (arg != null && !arg.getClass().getName().startsWith("java.") && !(arg.getClass().getName().startsWith("org.aspectj"))) {
                    Object userIdObj = ReflectUtil.getFieldValue(arg, "userId");
                    if (userIdObj != null) {
                        return new String[]{"", userNameFromUserId(userIdObj)};
                    }
                }
            }
        } catch (Exception ignored) {}
        return new String[]{"", ""};
    }

    private String userNameFromUserId(Object userIdObj) {
        try {
            Long userId = Long.valueOf(userIdObj.toString());
            SysUser u = userMapper.selectById(userId.intValue());
            if (u != null && StrUtil.isNotBlank(u.getRealName())) return u.getRealName();
            if (u != null && StrUtil.isNotBlank(u.getUsername())) return u.getUsername();
        } catch (Exception ignored) {}
        return "";
    }

    private String resolveApplicantName(String applyType, Object applyIdObj) {
        try {
            if (applyIdObj == null) return "";
            Long applyId = Long.valueOf(applyIdObj.toString());
            Long userId = null;
            switch (applyType) {
                case "LEAVE": {
                    LeaveApply l = leaveMapper.selectById(applyId.intValue());
                    userId = l != null && l.getUserId() != null ? l.getUserId().longValue() : null;
                    break;
                }
                case "OVERTIME": {
                    OvertimeApply o = overtimeMapper.selectById(applyId.intValue());
                    userId = o != null && o.getUserId() != null ? o.getUserId().longValue() : null;
                    break;
                }
                case "TRIP": {
                    BusinessTripApply t = tripMapper.selectById(applyId);
                    userId = t != null ? t.getUserId() : null;
                    break;
                }
                case "CLOCK_REPAIR": {
                    ClockRepairApply c = clockMapper.selectById(applyId);
                    userId = c != null ? c.getUserId() : null;
                    break;
                }
                case "RESIGNATION": {
                    ResignationApply r = resignationMapper.selectById(applyId);
                    userId = r != null ? r.getUserId() : null;
                    break;
                }
            }
            if (userId != null) {
                SysUser u = userMapper.selectById(userId.intValue());
                if (u != null && StrUtil.isNotBlank(u.getRealName())) {
                    return u.getRealName();
                }
                if (u != null && StrUtil.isNotBlank(u.getUsername())) {
                    return u.getUsername();
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    private String extractLastSegment(String uri) {
        if (StrUtil.isBlank(uri)) return "";
        String[] parts = uri.split("/");
        for (int i = parts.length - 1; i >= 0; i--) {
            if (StrUtil.isNotBlank(parts[i])) {
                return parts[i].replaceAll("\\{.*\\}", "id");
            }
        }
        return "";
    }

    private String extractSecondLastSegment(String uri) {
        if (StrUtil.isBlank(uri)) return "";
        String[] parts = uri.split("/");
        int lastIdx = -1;
        for (int i = parts.length - 1; i >= 0; i--) {
            if (StrUtil.isNotBlank(parts[i])) { lastIdx = i; break; }
        }
        if (lastIdx <= 0) return "";
        for (int i = lastIdx - 1; i >= 0; i--) {
            String p = parts[i];
            if (StrUtil.isNotBlank(p) && !p.equals("system") && !p.equals("admin") && !p.equals("client") && !p.equals("api") && !p.equals("auth")) {
                return p;
            }
        }
        return "";
    }
}