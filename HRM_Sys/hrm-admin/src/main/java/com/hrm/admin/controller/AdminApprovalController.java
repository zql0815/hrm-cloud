package com.hrm.admin.controller;

import com.hrm.common.config.GlobalConstant;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.*;
import com.hrm.common.mapper.*;
import com.hrm.admin.service.NoticeBroadcastService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/approval")
public class AdminApprovalController {

    // 员工端地址：本地默认 8080，上云用 HRM_clientBase 环境变量指向员工端公网地址
    @org.springframework.beans.factory.annotation.Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBase;

    // ===== 自动流转阈值：由系统按单据内容判断是否流转，审批人不再手动选择 =====
    private static final BigDecimal LEAVE_FORWARD_DAYS = new BigDecimal("3");        // 请假 ≥3 天流转 HR
    private static final BigDecimal TRIP_FORWARD_DAYS = new BigDecimal("3");         // 出差 ≥3 天流转 HR
    private static final BigDecimal TRIP_FORWARD_FEE = new BigDecimal("2000");       // 或预估费用 ≥2000 元
    private static final BigDecimal REIMBURSE_FORWARD_FEE = new BigDecimal("2000");  // 报销 ≥2000 元或超预算，HR 审后流转 Admin
    private static final BigDecimal OVERTIME_FORWARD_HOURS = new BigDecimal("8");    // 加班 ≥8 小时流转 HR

    // 待办角标 7 类申请并行统计（2 核机器 ForkJoin 公共池并行度只有 1，必须用独立小线程池）
    private static final ExecutorService PENDING_POOL = Executors.newFixedThreadPool(7, r -> {
        Thread t = new Thread(r, "approval-pending");
        t.setDaemon(true);
        return t;
    });

    private final OvertimeApplyMapper overtimeMapper;
    private final BusinessTripApplyMapper tripMapper;
    private final BusinessTripReimburseMapper reimburseMapper;
    private final ClockRepairApplyMapper clockMapper;
    private final LeaveApplyMapper leaveMapper;
    private final ResignationApplyMapper resignationMapper;
    private final RegularApplyMapper regularMapper;
    private final ApprovalFlowRecordMapper recordMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;
    private final SysNoticeMapper noticeMapper;
    private final NoticeBroadcastService noticeBroadcastService;
    private final RestTemplate restTemplate;

    public AdminApprovalController(OvertimeApplyMapper overtimeMapper,
                                   BusinessTripApplyMapper tripMapper,
                                   BusinessTripReimburseMapper reimburseMapper,
                                   ClockRepairApplyMapper clockMapper,
                                   LeaveApplyMapper leaveMapper,
                                   ResignationApplyMapper resignationMapper,
                                   RegularApplyMapper regularMapper,
                                   ApprovalFlowRecordMapper recordMapper,
                                   SysUserRoleMapper userRoleMapper,
                                   SysRoleMapper roleMapper,
                                   SysDeptMapper deptMapper,
                                   SysUserMapper userMapper,
                                   SysNoticeMapper noticeMapper,
                                   NoticeBroadcastService noticeBroadcastService,
                                   RestTemplate restTemplate) {
        this.overtimeMapper = overtimeMapper;
        this.tripMapper = tripMapper;
        this.reimburseMapper = reimburseMapper;
        this.clockMapper = clockMapper;
        this.leaveMapper = leaveMapper;
        this.resignationMapper = resignationMapper;
        this.regularMapper = regularMapper;
        this.recordMapper = recordMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleMapper = roleMapper;
        this.deptMapper = deptMapper;
        this.userMapper = userMapper;
        this.noticeMapper = noticeMapper;
        this.noticeBroadcastService = noticeBroadcastService;
        this.restTemplate = restTemplate;
    }

    @GetMapping("/tripReimburse/list")
    public ResponseResult<List<BusinessTripReimburse>> listTripReimburse() {
        return ResponseResult.success(reimburseMapper.selectAll());
    }

    @GetMapping("/records")
    public ResponseResult<List<ApprovalFlowRecord>> getRecords(@RequestParam String applyType,
                                                                @RequestParam Long applyId) {
        return ResponseResult.success(recordMapper.selectByApply(applyType, applyId));
    }

    @GetMapping("/pendingCount")
    public ResponseResult<Map<String, Object>> pendingCount(@RequestParam Long userId) {
        // 一次联表查询拿角色，替代 hasRole 两次逐条查 role
        List<String> roleKeys = userId == null ? java.util.Collections.emptyList()
                : userRoleMapper.selectRoleKeysByUserId(userId);
        boolean all = false;
        if (roleKeys != null) {
            for (String k : roleKeys) {
                if (k != null && (GlobalConstant.ROLE_KEY_ADMIN.equalsIgnoreCase(k.trim())
                        || GlobalConstant.ROLE_KEY_HR.equalsIgnoreCase(k.trim()))) {
                    all = true;
                    break;
                }
            }
        }
        final boolean allFlag = all;
        final Long uid = userId;

        // 7 类申请并行查询统计，原来串行 7 次 selectAll 约 0.8~1s
        CompletableFuture<Long> fOvertime = CompletableFuture.supplyAsync(() -> countPending(
                overtimeMapper.selectAll(), allFlag, uid,
                o -> ((OvertimeApply) o).getAuditStatus(),
                o -> ((OvertimeApply) o).getCurrentAuditorId() == null ? null : ((OvertimeApply) o).getCurrentAuditorId().longValue()), PENDING_POOL);
        CompletableFuture<Long> fTrip = CompletableFuture.supplyAsync(() -> countPending(
                tripMapper.selectAll(), allFlag, uid,
                o -> ((BusinessTripApply) o).getAuditStatus(),
                o -> ((BusinessTripApply) o).getCurrentAuditorId()), PENDING_POOL);
        CompletableFuture<Long> fReimburse = CompletableFuture.supplyAsync(() -> countPending(
                reimburseMapper.selectAll(), allFlag, uid,
                o -> ((BusinessTripReimburse) o).getAuditStatus(),
                o -> ((BusinessTripReimburse) o).getCurrentAuditorId()), PENDING_POOL);
        CompletableFuture<Long> fClock = CompletableFuture.supplyAsync(() -> countPending(
                clockMapper.selectAll(), allFlag, uid,
                o -> ((ClockRepairApply) o).getAuditStatus(),
                o -> ((ClockRepairApply) o).getCurrentAuditorId()), PENDING_POOL);
        CompletableFuture<Long> fLeave = CompletableFuture.supplyAsync(() -> countPending(
                leaveMapper.selectAllBrief(), allFlag, uid,
                o -> ((LeaveApply) o).getAuditStatus(),
                o -> ((LeaveApply) o).getCurrentAuditorId() == null ? null : ((LeaveApply) o).getCurrentAuditorId().longValue()), PENDING_POOL);
        CompletableFuture<Long> fResign = CompletableFuture.supplyAsync(() -> countPending(
                resignationMapper.selectAll(), allFlag, uid,
                o -> ((ResignationApply) o).getAuditStatus(),
                o -> ((ResignationApply) o).getCurrentAuditorId()), PENDING_POOL);
        CompletableFuture<Long> fRegular = CompletableFuture.supplyAsync(() -> countPending(
                regularMapper.selectAll(), allFlag, uid,
                o -> ((RegularApply) o).getAuditStatus(),
                o -> ((RegularApply) o).getCurrentAuditorId()), PENDING_POOL);

        CompletableFuture.allOf(fOvertime, fTrip, fReimburse, fClock, fLeave, fResign, fRegular).join();
        long overtimeCount = fOvertime.join();
        long tripCount = fTrip.join();
        long reimburseCount = fReimburse.join();
        long clockCount = fClock.join();
        long leaveCount = fLeave.join();
        long resignCount = fResign.join();
        long regularCount = fRegular.join();

        long count = overtimeCount + tripCount + reimburseCount + clockCount
                + leaveCount + resignCount + regularCount;

        /* detail：按申请类型拆开，前端每个审批子菜单只报自己这一类的数量 */
        Map<String, Object> detail = new HashMap<>();
        detail.put("overtime", overtimeCount);
        detail.put("trip", tripCount);
        detail.put("tripReimburse", reimburseCount);
        detail.put("leave", leaveCount);
        detail.put("clock", clockCount);
        detail.put("resign", resignCount);
        detail.put("regular", regularCount);

        Map<String, Object> data = new HashMap<>();
        data.put("count", count);
        data.put("detail", detail);
        return ResponseResult.success(data);
    }

    private long countPending(List<?> list, boolean all, Long userId,
                              java.util.function.Function<Object, String> statusFn,
                              java.util.function.Function<Object, Long> auditorFn) {
        if (list == null) return 0;
        long n = 0;
        for (Object o : list) {
            String st = statusFn.apply(o);
            if (st == null || !"PENDING".equalsIgnoreCase(st.trim())) continue;
            if (all) { n++; continue; }
            Long auditor = auditorFn.apply(o);
            if (auditor != null && auditor.equals(userId)) n++;
        }
        return n;
    }

    @PostMapping("/approve")
    @Transactional
    public ResponseResult<Void> approve(@RequestBody Map<String, Object> params) {
        String applyType = (String) params.get("applyType");
        Long applyId = Long.valueOf(params.get("applyId").toString());
        Long auditorId = Long.valueOf(params.get("auditorId").toString());
        String remark = (String) params.getOrDefault("remark", "");
        try {
            doApprove(applyType, applyId, auditorId, remark);
            String finalStatus = resolveStatus(applyType, applyId);
            if ("approved".equals(finalStatus)) {
                Long receiverId = resolveApplicant(applyType, applyId);
                if (receiverId != null) notifyClient(receiverId, auditorId, applyType, applyId, "APPROVE", remark);
            }
            return ResponseResult.success(null);
        } catch (RuntimeException e) {
            return ResponseResult.failure("500", e.getMessage());
        }
    }

    @PostMapping("/reject")
    @Transactional
    public ResponseResult<Void> reject(@RequestBody Map<String, Object> params) {
        String applyType = (String) params.get("applyType");
        Long applyId = Long.valueOf(params.get("applyId").toString());
        Long auditorId = Long.valueOf(params.get("auditorId").toString());
        String remark = (String) params.getOrDefault("remark", "");
        try {
            doReject(applyType, applyId, auditorId, remark);
            Long receiverId = resolveApplicant(applyType, applyId);
            if (receiverId != null) notifyClient(receiverId, auditorId, applyType, applyId, "REJECT", remark);
            return ResponseResult.success(null);
        } catch (RuntimeException e) {
            return ResponseResult.failure("500", e.getMessage());
        }
    }

    private String resolveStatus(String applyType, Long applyId) {
        ApplyHolder h = load(applyType, applyId);
        return h != null ? h.auditStatus : null;
    }

    private Long resolveApplicant(String applyType, Long applyId) {
        ApplyHolder h = load(applyType, applyId);
        return h != null ? h.userId : null;
    }

    private void notifyClient(Long receiverId, Long auditorId, String applyType,
                               Long applyId, String action, String remark) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("receiverId", receiverId);
            body.put("senderId", auditorId);
            String typeLabel = typeLabel(applyType);
            String title;
            if ("APPROVE".equals(action)) {
                title = typeLabel + "申请已通过";
            } else if ("REJECT".equals(action)) {
                title = typeLabel + "申请已驳回";
            } else {
                title = typeLabel + "申请已批准并流转";
            }
            body.put("title", title);
            body.put("content", "审批人：" + userName(auditorId) + "。"
                    + (remark != null && !remark.trim().isEmpty() ? "审批意见：" + remark : ""));
            body.put("msgType", "APPROVE".equals(action) ? "APPROVE" : ("REJECT".equals(action) ? "REJECT" : "APPROVE"));
            body.put("bizType", applyType);
            body.put("bizId", applyId);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String url = clientBase + "/message/internal/notify";
            System.out.println("[NOTIFY] 发送通知 -> userId=" + receiverId + " url=" + url + " body=" + body);
            restTemplate.postForEntity(url, new HttpEntity<>(body, headers), String.class);
            System.out.println("[NOTIFY] 通知发送成功 userId=" + receiverId);
        } catch (Exception e) {
            System.err.println("[NOTIFY] 通知发送失败 userId=" + receiverId + " error=" + e.getMessage());
            e.printStackTrace();
        }
    }

    private String typeLabel(String applyType) {
        if (applyType == null) return "申请";
        switch (applyType.toUpperCase()) {
            case "OVERTIME": return "加班";
            case "TRIP": return "出差";
            case "TRIP_REIMBURSE": return "出差报销";
            case "LEAVE": return "请假";
            case "CLOCK_REPAIR": return "补卡";
            case "RESIGNATION": return "离职";
            case "REGULAR": return "转正";
            default: return "申请";
        }
    }

    private String userName(Long userId) {
        if (userId == null) return "管理员";
        SysUser u = userMapper.selectById(userId.intValue());
        return u != null && u.getRealName() != null ? u.getRealName() : "管理员";
    }

    /**
     * 自动流转规则（系统按单据内容判断，审批人只点同意/驳回）：
     *  - 请假：≥3 天 → 主管通过后流转 HR；<3 天主管终审
     *  - 出差：≥3 天 或 预估费用 ≥2000 → 流转 HR；否则主管终审
     *  - 报销：主管→HR 固定流转；HR 审后若超预算 或 实际 ≥2000 → 流转 Admin，否则 HR 终审
     *  - 加班：≥8 小时 → 流转 HR；否则主管终审
     *  - 补卡：不流转，主管单层终审（已有 2 天补卡窗口校验，风险低）
     *  - 转正/离职：固定两级 主管→HR，HR 终审
     *  - Admin 审批在 doApprove 里恒为终审，不走本方法
     */
    private boolean needForward(ApplyHolder h, int currentLevel) {
        if (currentLevel >= 3) return false;
        switch (h.type) {
            case "REGULAR":
            case "RESIGNATION":
                return currentLevel == 1;
            case "CLOCK_REPAIR":
                return false;
            case "LEAVE":
                return currentLevel == 1 && h.totalDay != null
                        && h.totalDay.compareTo(LEAVE_FORWARD_DAYS) >= 0;
            case "TRIP":
                return currentLevel == 1
                        && ((h.totalDay != null && h.totalDay.compareTo(TRIP_FORWARD_DAYS) >= 0)
                        || (h.totalFee != null && h.totalFee.compareTo(TRIP_FORWARD_FEE) >= 0));
            case "OVERTIME":
                return currentLevel == 1 && h.overtimeHours != null
                        && h.overtimeHours.compareTo(OVERTIME_FORWARD_HOURS) >= 0;
            case "TRIP_REIMBURSE":
                if (currentLevel == 1) return true;
                boolean overBudget = h.actualTotalFee != null && h.tripTotalFee != null
                        && h.actualTotalFee.compareTo(h.tripTotalFee) > 0;
                boolean bigAmount = h.actualTotalFee != null
                        && h.actualTotalFee.compareTo(REIMBURSE_FORWARD_FEE) >= 0;
                return overBudget || bigAmount;
            default:
                return false;
        }
    }

    private void doApprove(String applyType, Long applyId, Long auditorId, String remark) {
        ApplyHolder h = load(applyType, applyId);
        if (h == null) throw new RuntimeException("申请单不存在");

        validateAuditor(h, auditorId);

        String oldStatus = h.auditStatus;

        boolean isAdmin = hasRole(auditorId, GlobalConstant.ROLE_KEY_ADMIN);
        int currentLevel = h.auditLevel != null ? h.auditLevel : 1;

        String afterStatus;
        Long nextAuditorId;
        Integer nextLevel;

        if (isAdmin) {
            // 管理员审批永远是终审
            afterStatus = "approved";
            nextAuditorId = null;
            nextLevel = null;
        } else if (!needForward(h, currentLevel)) {
            // 系统按规则判定：未达流转门槛，本级即终审
            afterStatus = "approved";
            nextAuditorId = null;
            nextLevel = null;
        } else {
            String nextRoleKey;
            if (currentLevel == 1) {
                nextRoleKey = GlobalConstant.ROLE_KEY_HR;
            } else {
                nextRoleKey = GlobalConstant.ROLE_KEY_ADMIN;
            }
            nextAuditorId = findUserByRole(nextRoleKey);
            if (nextAuditorId == null) {
                afterStatus = "approved";
                nextLevel = null;
            } else {
                afterStatus = "pending";
                nextLevel = currentLevel + 1;
            }
        }

        updateStatus(h, afterStatus, nextAuditorId, null, nextLevel);

        ApprovalFlowRecord rec = buildRecord(applyType, applyId, auditorId, "PASS", remark, afterStatus);
        recordMapper.insert(rec);

        triggerClockRecalcIfNeeded(h, oldStatus, afterStatus);

        if ("RESIGNATION".equalsIgnoreCase(applyType) && "approved".equals(afterStatus)) {
            deactivateResignedUser(h);
            notifyHandoverPerson(h);
        }

        if ("REGULAR".equalsIgnoreCase(applyType) && "approved".equals(afterStatus)) {
            regularizeUser(h, auditorId);
        }

        if ("pending".equals(afterStatus) && nextAuditorId != null) {
            Map<String, Object> body = new HashMap<>();
            body.put("receiverId", nextAuditorId);
            body.put("senderId", auditorId);
            body.put("title", "待您审批：" + typeLabel(applyType) + "申请");
            body.put("content", userName(auditorId) + " 已审批并流转到您，请及时处理");
            body.put("msgType", "SYSTEM");
            body.put("bizType", applyType);
            body.put("bizId", applyId);
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                restTemplate.postForEntity(clientBase + "/message/internal/notify",
                        new HttpEntity<>(body, headers), String.class);
            } catch (Exception ignored) {}
        }
    }

    private void deactivateResignedUser(ApplyHolder h) {
        if (h == null || h.userId == null) return;
        SysUser user = userMapper.selectById(h.userId.intValue());
        if (user == null) return;

        LocalDate resignDate = h.expectLeaveDate != null ? h.expectLeaveDate : LocalDate.now();

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setResignDate(resignDate);
        update.setStatus(0);
        userMapper.updateById(update);

        userRoleMapper.deleteByUserId(user.getId().longValue());
    }

    private void regularizeUser(ApplyHolder h, Long auditorId) {
        if (h == null || h.userId == null) return;
        SysUser user = userMapper.selectById(h.userId.intValue());
        if (user == null) return;

        LocalDate formalDate = h.expectDate != null ? h.expectDate : LocalDate.now();

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setFormalDate(formalDate);
        userMapper.updateById(update);

        String name = user.getRealName() != null ? user.getRealName() : "该员工";
        SysNotice notice = new SysNotice();
        notice.setTitle("恭喜 " + name + " 正式转正");
        notice.setContent(name + " 已于 " + formalDate
                + " 通过转正审批，正式成为公司正式员工。");
        notice.setNoticeType("公告");
        notice.setPublishStatus(1);
        notice.setPublishTime(LocalDateTime.now());
        notice.setCreateBy(auditorId);
        noticeMapper.insert(notice);

        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    noticeBroadcastService.broadcast(notice);
                }
            });
        } else {
            noticeBroadcastService.broadcast(notice);
        }
    }

    private void notifyHandoverPerson(ApplyHolder h) {
        if (h == null || h.handoverPersonId == null || h.userId == null) return;
        SysUser applicant = userMapper.selectById(h.userId.intValue());
        String applicantName = applicant != null && applicant.getRealName() != null
                ? applicant.getRealName() : "离职员工";
        LocalDate leaveDate = h.expectLeaveDate != null ? h.expectLeaveDate : LocalDate.now();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("receiverId", h.handoverPersonId);
            body.put("senderId", h.userId);
            body.put("title", "工作交接通知");
            body.put("content", applicantName + " 的离职申请已审批通过，离职日期：" + leaveDate
                    + "，请及时与其完成工作交接");
            body.put("msgType", "SYSTEM");
            body.put("bizType", "RESIGNATION");
            body.put("bizId", h.id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            restTemplate.postForEntity(clientBase + "/message/internal/notify",
                    new HttpEntity<>(body, headers), String.class);
        } catch (Exception e) {
            System.err.println("[NOTIFY] 交接人通知失败 userId=" + h.handoverPersonId + " error=" + e.getMessage());
        }
    }

    private void doReject(String applyType, Long applyId, Long auditorId, String remark) {
        if ("RESIGNATION".equalsIgnoreCase(applyType)) {
            throw new RuntimeException("离职申请不支持驳回。根据《劳动合同法》，员工提前通知离职是法定权利，企业无权拒绝。如需沟通请联系申请人。");
        }
        if (remark == null || remark.trim().isEmpty()) {
            throw new RuntimeException("驳回申请必须填写理由");
        }
        ApplyHolder h = load(applyType, applyId);
        if (h == null) throw new RuntimeException("申请单不存在");

        validateAuditor(h, auditorId);

        String oldStatus = h.auditStatus;
        updateStatus(h, "rejected", null, null, null);

        ApprovalFlowRecord rec = buildRecord(applyType, applyId, auditorId, "REJECT", remark, "rejected");
        recordMapper.insert(rec);

        triggerClockRecalcIfNeeded(h, oldStatus, "rejected");
    }

    private boolean hasRole(Long userId, String roleKey) {
        if (userId == null) return false;
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) return false;
        for (Long roleId : roleIds) {
            SysRole role = roleMapper.selectById(roleId);
            if (role != null && roleKey.equalsIgnoreCase(role.getRoleKey())) {
                return true;
            }
        }
        return false;
    }

    private Long findUserByRole(String roleKey) {
        List<SysRole> allRoles = roleMapper.selectAll();
        Long matchedRoleId = null;
        if (allRoles != null) {
            for (SysRole r : allRoles) {
                if (roleKey.equalsIgnoreCase(r.getRoleKey())) {
                    matchedRoleId = r.getId();
                    break;
                }
            }
        }
        if (matchedRoleId == null) return null;
        List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(matchedRoleId);
        if (userIds != null && !userIds.isEmpty()) return userIds.get(0);
        return null;
    }

    private void triggerClockRecalcIfNeeded(ApplyHolder h, String oldStatus, String newStatus) {
        if (h.userId == null) return;
        boolean wasApproved = "approved".equalsIgnoreCase(oldStatus);
        boolean nowApproved = "approved".equalsIgnoreCase(newStatus);
        if (wasApproved == nowApproved) return;

        switch (h.type.toUpperCase()) {
            case "CLOCK_REPAIR": {
                if (h.targetClockTime == null) return;
                try {
                    LocalDate date = h.targetClockTime.toLocalDate();
                    String url = clientBase + "/attendance/recalc?userId=" + h.userId + "&date=" + date;
                    restTemplate.postForEntity(url, null, String.class);
                } catch (Exception ignored) {}
                break;
            }
            case "OVERTIME":
            case "TRIP":
            case "LEAVE": {
                if (h.startTime == null || h.endTime == null) return;
                try {
                    LocalDate start = h.startTime.toLocalDate();
                    LocalDate end = h.endTime.toLocalDate();
                    for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                        String url = clientBase + "/attendance/recalc?userId=" + h.userId + "&date=" + d;
                        restTemplate.postForEntity(url, null, String.class);
                    }
                } catch (Exception ignored) {}
                break;
            }
            default: break;
        }
    }

    private void validateAuditor(ApplyHolder h, Long auditorId) {
        if (!"PENDING".equalsIgnoreCase(h.auditStatus)) {
            throw new RuntimeException("当前状态不可审批：" + h.auditStatus);
        }
        if (isAdminOrHr(auditorId)) {
            return;
        }
        if (h.currentAuditorId == null) {
            throw new RuntimeException("未指定审批人，无法审批");
        }
        if (!h.currentAuditorId.equals(auditorId)) {
            throw new RuntimeException("当前审批人不是您，无权审批");
        }
    }

    private boolean isAdminOrHr(Long userId) {
        if (userId == null) return false;
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);
        if (roleIds == null || roleIds.isEmpty()) return false;
        for (Long roleId : roleIds) {
            SysRole role = roleMapper.selectById(roleId);
            if (role != null && role.getRoleKey() != null) {
                String key = role.getRoleKey().toLowerCase();
                if (GlobalConstant.ROLE_KEY_ADMIN.equalsIgnoreCase(key)
                        || GlobalConstant.ROLE_KEY_HR.equalsIgnoreCase(key)) {
                    return true;
                }
            }
        }
        return false;
    }

    private ApprovalFlowRecord buildRecord(String applyType, Long applyId, Long auditorId,
                                            String action, String remark, String afterStatus) {
        ApprovalFlowRecord r = new ApprovalFlowRecord();
        r.setApplyType(applyType);
        r.setApplyId(applyId);
        r.setAuditorId(auditorId);
        r.setAction(action);
        r.setRemark(remark);
        r.setAfterStatus(afterStatus);
        r.setAuditTime(LocalDateTime.now());
        return r;
    }

    private void updateStatus(ApplyHolder h, String status, Long currentAuditorId,
                              Long currentNodeId, Integer auditLevel) {
        switch (h.type) {
            case "OVERTIME": {
                OvertimeApply o = new OvertimeApply();
                o.setId(h.id.intValue());
                o.setAuditStatus(status);
                o.setCurrentAuditorId(currentAuditorId != null ? currentAuditorId.intValue() : null);
                o.setCurrentNodeId(currentNodeId != null ? currentNodeId.intValue() : null);
                o.setAuditLevel(auditLevel);
                overtimeMapper.update(o);
                break;
            }
            case "TRIP": {
                BusinessTripApply t = new BusinessTripApply();
                t.setId(h.id);
                t.setAuditStatus(status);
                t.setCurrentAuditorId(currentAuditorId);
                t.setCurrentNodeId(currentNodeId);
                t.setAuditLevel(auditLevel);
                tripMapper.update(t);
                break;
            }
            case "CLOCK_REPAIR": {
                ClockRepairApply c = new ClockRepairApply();
                c.setId(h.id);
                c.setAuditStatus(status);
                c.setCurrentAuditorId(currentAuditorId);
                c.setCurrentNodeId(currentNodeId);
                c.setAuditLevel(auditLevel);
                clockMapper.update(c);
                break;
            }
            case "LEAVE": {
                LeaveApply l = new LeaveApply();
                l.setId(h.id.intValue());
                l.setAuditStatus(status);
                l.setCurrentAuditorId(currentAuditorId != null ? currentAuditorId.intValue() : null);
                l.setCurrentNodeId(currentNodeId != null ? currentNodeId.intValue() : null);
                l.setAuditLevel(auditLevel);
                leaveMapper.update(l);
                break;
            }
            case "RESIGNATION": {
                ResignationApply r = new ResignationApply();
                r.setId(h.id);
                r.setAuditStatus(status);
                r.setCurrentAuditorId(currentAuditorId);
                r.setCurrentNodeId(currentNodeId);
                r.setAuditLevel(auditLevel);
                resignationMapper.update(r);
                break;
            }
            case "REGULAR": {
                RegularApply r = new RegularApply();
                r.setId(h.id);
                r.setAuditStatus(status);
                r.setCurrentAuditorId(currentAuditorId);
                r.setCurrentNodeId(currentNodeId);
                r.setAuditLevel(auditLevel);
                regularMapper.update(r);
                break;
            }
            case "TRIP_REIMBURSE": {
                BusinessTripReimburse r = new BusinessTripReimburse();
                r.setId(h.id);
                r.setAuditStatus(status);
                r.setCurrentAuditorId(currentAuditorId);
                r.setAuditLevel(auditLevel);
                reimburseMapper.update(r);
                if (h.tripApplyId != null) {
                    BusinessTripApply t = new BusinessTripApply();
                    t.setId(h.tripApplyId);
                    if ("approved".equalsIgnoreCase(status)) {
                        t.setReimburseStatus("已报销");
                    } else if ("rejected".equalsIgnoreCase(status)) {
                        t.setReimburseStatus("已驳回");
                    } else if ("pending".equalsIgnoreCase(status)) {
                        t.setReimburseStatus("审批中");
                    }
                    tripMapper.update(t);
                }
                break;
            }
        }
    }

    private ApplyHolder load(String applyType, Long applyId) {
        switch (applyType.toUpperCase()) {
            case "OVERTIME": {
                OvertimeApply o = overtimeMapper.selectById(applyId.intValue());
                if (o == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "OVERTIME";
                h.id = applyId;
                h.userId = o.getUserId() != null ? o.getUserId().longValue() : null;
                h.auditStatus = o.getAuditStatus();
                h.currentAuditorId = o.getCurrentAuditorId() != null ? o.getCurrentAuditorId().longValue() : null;
                h.auditLevel = o.getAuditLevel();
                h.startTime = o.getStartTime();
                h.endTime = o.getEndTime();
                h.overtimeHours = o.getOvertimeHours();
                return h;
            }
            case "TRIP": {
                BusinessTripApply t = tripMapper.selectById(applyId);
                if (t == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "TRIP";
                h.id = applyId;
                h.userId = t.getUserId();
                h.auditStatus = t.getAuditStatus();
                h.currentAuditorId = t.getCurrentAuditorId();
                h.auditLevel = t.getAuditLevel();
                h.startTime = t.getStartTime();
                h.endTime = t.getEndTime();
                h.totalDay = t.getTotalDay();
                h.totalFee = t.getTotalFee();
                return h;
            }
            case "CLOCK_REPAIR": {
                ClockRepairApply c = clockMapper.selectById(applyId);
                if (c == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "CLOCK_REPAIR";
                h.id = applyId;
                h.userId = c.getUserId();
                h.auditStatus = c.getAuditStatus();
                h.currentAuditorId = c.getCurrentAuditorId();
                h.auditLevel = c.getAuditLevel();
                h.targetClockTime = c.getTargetClockTime();
                return h;
            }
            case "LEAVE": {
                LeaveApply l = leaveMapper.selectById(applyId.intValue());
                if (l == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "LEAVE";
                h.id = applyId;
                h.userId = l.getUserId() != null ? l.getUserId().longValue() : null;
                h.auditStatus = l.getAuditStatus();
                h.currentAuditorId = l.getCurrentAuditorId() != null ? l.getCurrentAuditorId().longValue() : null;
                h.auditLevel = l.getAuditLevel();
                h.startTime = l.getStartTime();
                h.endTime = l.getEndTime();
                h.totalDay = l.getTotalDay();
                return h;
            }
            case "RESIGNATION": {
                ResignationApply r = resignationMapper.selectById(applyId);
                if (r == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "RESIGNATION";
                h.id = applyId;
                h.userId = r.getUserId();
                h.auditStatus = r.getAuditStatus();
                h.currentAuditorId = r.getCurrentAuditorId();
                h.auditLevel = r.getAuditLevel();
                h.expectLeaveDate = r.getExpectLeaveDate();
                h.handoverPersonId = r.getHandoverPersonId();
                return h;
            }
            case "REGULAR": {
                RegularApply r = regularMapper.selectById(applyId);
                if (r == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "REGULAR";
                h.id = applyId;
                h.userId = r.getUserId();
                h.auditStatus = r.getAuditStatus();
                h.currentAuditorId = r.getCurrentAuditorId();
                h.auditLevel = r.getAuditLevel();
                h.expectDate = r.getExpectDate();
                return h;
            }
            case "TRIP_REIMBURSE": {
                BusinessTripReimburse r = reimburseMapper.selectById(applyId);
                if (r == null) return null;
                ApplyHolder h = new ApplyHolder();
                h.type = "TRIP_REIMBURSE";
                h.id = applyId;
                h.userId = r.getUserId();
                h.auditStatus = r.getAuditStatus();
                h.currentAuditorId = r.getCurrentAuditorId();
                h.auditLevel = r.getAuditLevel();
                h.tripApplyId = r.getTripApplyId();
                h.actualTotalFee = r.getActualTotalFee();
                if (r.getTripApplyId() != null) {
                    BusinessTripApply trip = tripMapper.selectById(r.getTripApplyId());
                    if (trip != null) h.tripTotalFee = trip.getTotalFee();
                }
                return h;
            }
            default: return null;
        }
    }

    private static class ApplyHolder {
        String type;
        Long id;
        Long userId;
        String auditStatus;
        Long currentAuditorId;
        Integer auditLevel;
        Long tripApplyId;
        LocalDateTime targetClockTime;
        LocalDateTime startTime;
        LocalDateTime endTime;
        LocalDate expectLeaveDate;
        LocalDate expectDate;
        Long handoverPersonId;
        // 自动流转规则用到的业务量：天数 / 费用 / 加班时长
        BigDecimal totalDay;
        BigDecimal totalFee;
        BigDecimal actualTotalFee;
        BigDecimal tripTotalFee;
        BigDecimal overtimeHours;
    }
}