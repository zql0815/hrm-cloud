package com.hrm.admin.controller;

import com.hrm.admin.util.AdminDataScope;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysUser;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.entity.SysWorkCalendarPublish;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysUserMapper;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import com.hrm.common.mapper.SysWorkCalendarPublishMapper;
import com.hrm.common.utils.WorkCalendarSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/admin/workCalendar")
public class AdminWorkCalendarController {

    private static final long GLOBAL_DEPT_ID = 0L;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SysWorkCalendarMapper sysWorkCalendarMapper;
    private final SysWorkCalendarPublishMapper sysWorkCalendarPublishMapper;
    private final SysDeptMapper sysDeptMapper;
    private final SysUserMapper sysUserMapper;
    private final AdminDataScope adminDataScope;

    /* 员工端门户地址：日历改完顺手通知它推 SSE，在线员工页面不用刷就能变 */
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${hrm.client.base-url:http://localhost:8080}")
    private String clientBaseUrl;

    public AdminWorkCalendarController(SysWorkCalendarMapper sysWorkCalendarMapper,
                                       SysWorkCalendarPublishMapper sysWorkCalendarPublishMapper,
                                       SysDeptMapper sysDeptMapper,
                                       SysUserMapper sysUserMapper,
                                       AdminDataScope adminDataScope) {
        this.sysWorkCalendarMapper = sysWorkCalendarMapper;
        this.sysWorkCalendarPublishMapper = sysWorkCalendarPublishMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysUserMapper = sysUserMapper;
        this.adminDataScope = adminDataScope;
    }

    @GetMapping("/month")
    public ResponseResult<List<SysWorkCalendar>> month(@RequestParam String yearMonth,
                                                       @RequestHeader(value = "token", required = false) String token) {
        Long userId = adminDataScope.currentUserId(token);
        YearMonth ym = YearMonth.parse(yearMonth);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        if (adminDataScope.isAdminOrHr(userId)) {
            List<SysWorkCalendar> global = sysWorkCalendarMapper.selectByMonthAndDept(start, end, GLOBAL_DEPT_ID);
            List<SysWorkCalendar> all = new ArrayList<>(global);
            Set<Long> deptIds = listDeptIds();
            for (Long deptId : deptIds) {
                all.addAll(sysWorkCalendarMapper.selectByMonthAndDept(start, end, deptId));
            }
            return ResponseResult.success(all);
        }

        if (!adminDataScope.isLeader(userId)) {
            return ResponseResult.failure("无权访问工作日历管理");
        }
        Long ownDeptId = adminDataScope.getUserDeptId(userId);
        if (ownDeptId == null) {
            return ResponseResult.failure("未找到所属部门，无法维护日历");
        }
        // 主管只看得到本部门记录会丢失全公司节假日，这里合并全局记录（只读展示用，写入仍受 resolveDeptId 限制）
        List<SysWorkCalendar> list = new ArrayList<>(sysWorkCalendarMapper.selectByMonthAndDept(start, end, GLOBAL_DEPT_ID));
        list.addAll(sysWorkCalendarMapper.selectByMonthAndDept(start, end, ownDeptId));
        return ResponseResult.success(list);
    }

    @GetMapping("/scope")
    public ResponseResult<Set<Long>> scope(@RequestHeader(value = "token", required = false) String token) {
        Long userId = adminDataScope.currentUserId(token);
        if (adminDataScope.isAdminOrHr(userId)) {
            Set<Long> ids = new HashSet<>();
            ids.add(GLOBAL_DEPT_ID);
            ids.addAll(listDeptIds());
            return ResponseResult.success(ids);
        }
        return ResponseResult.success(adminDataScope.collectManagedDeptIds(userId));
    }

    @GetMapping("/myDept")
    public ResponseResult<SysDept> myDept(@RequestHeader(value = "token", required = false) String token) {
        Long userId = adminDataScope.currentUserId(token);
        Long deptId = adminDataScope.getUserDeptId(userId);
        if (deptId == null) {
            return ResponseResult.success(null);
        }
        return ResponseResult.success(sysDeptMapper.selectById(deptId));
    }

    /**
     * 发布排班：把该月该范围的"当前生效排班"整月存成快照，门户只读快照。
     */
    @PostMapping("/publish")
    public ResponseResult<Map<String, Object>> publish(@RequestParam String yearMonth,
                                                       @RequestParam(value = "deptId", required = false) Long deptId,
                                                       @RequestHeader(value = "token", required = false) String token) {
        Long userId = adminDataScope.currentUserId(token);
        Long targetDeptId = resolveDeptId(userId, deptId);
        if (targetDeptId == null) {
            return ResponseResult.failure("无权发布该部门日历");
        }
        YearMonth ym = YearMonth.parse(yearMonth);
        List<SysWorkCalendar> effective = sysWorkCalendarMapper.selectEffectiveByMonth(
                ym.atDay(1), ym.atEndOfMonth(), targetDeptId);

        SysWorkCalendarPublish current = new SysWorkCalendarPublish();
        current.setCalendarMonth(yearMonth);
        current.setDeptId(targetDeptId);
        current.setSnapshot(WorkCalendarSnapshot.toJson(effective));
        current.setPublishBy(publisherName(userId));

        SysWorkCalendarPublish exists = sysWorkCalendarPublishMapper.selectByMonthAndDept(yearMonth, targetDeptId);
        if (exists == null) {
            sysWorkCalendarPublishMapper.insert(current);
        } else {
            sysWorkCalendarPublishMapper.update(current);
        }

        SysWorkCalendarPublish saved = sysWorkCalendarPublishMapper.selectByMonthAndDept(yearMonth, targetDeptId);
        Map<String, Object> data = new HashMap<>();
        data.put("published", true);
        data.put("dirty", false);
        data.put("days", effective.size());
        data.put("publishTime", saved == null || saved.getPublishTime() == null ? null : saved.getPublishTime().format(TIME_FMT));
        data.put("publishBy", saved == null ? null : saved.getPublishBy());
        notifyClient(yearMonth, targetDeptId);
        return ResponseResult.success(data);
    }

    /**
     * 发布状态：是否发布过、上次发布时间、以及当前排班相对已发布快照是否有改动。
     */
    @GetMapping("/publishStatus")
    public ResponseResult<Map<String, Object>> publishStatus(@RequestParam String yearMonth,
                                                             @RequestParam(value = "deptId", required = false) Long deptId,
                                                             @RequestHeader(value = "token", required = false) String token) {
        Long userId = adminDataScope.currentUserId(token);
        Long targetDeptId = resolveDeptId(userId, deptId);
        if (targetDeptId == null) {
            return ResponseResult.failure("无权查看该部门日历");
        }
        YearMonth ym = YearMonth.parse(yearMonth);
        String nowJson = WorkCalendarSnapshot.toJson(sysWorkCalendarMapper.selectEffectiveByMonth(
                ym.atDay(1), ym.atEndOfMonth(), targetDeptId));

        SysWorkCalendarPublish publish = sysWorkCalendarPublishMapper.selectByMonthAndDept(yearMonth, targetDeptId);
        Map<String, Object> data = new HashMap<>();
        if (publish == null) {
            data.put("published", false);
            data.put("dirty", false);
            data.put("publishTime", null);
            data.put("publishBy", null);
        } else {
            data.put("published", true);
            data.put("dirty", !nowJson.equals(publish.getSnapshot() == null ? "" : publish.getSnapshot()));
            data.put("publishTime", publish.getPublishTime() == null ? null : publish.getPublishTime().format(TIME_FMT));
            data.put("publishBy", publish.getPublishBy());
        }
        return ResponseResult.success(data);
    }

    @PostMapping
    public ResponseResult<Void> save(@RequestBody SysWorkCalendar calendar,
                                     @RequestHeader(value = "token", required = false) String token) {
        if (calendar == null || calendar.getCalendarDate() == null) {
            return ResponseResult.failure("日期不能为空");
        }
        Long userId = adminDataScope.currentUserId(token);
        Long deptId = resolveDeptId(userId, calendar.getDeptId());
        if (deptId == null) {
            return ResponseResult.failure("无权操作该部门日历");
        }
        calendar.setDeptId(deptId);
        SysWorkCalendar exists = sysWorkCalendarMapper.selectByDateAndDept(calendar.getCalendarDate(), deptId);
        if (exists != null) {
            calendar.setId(exists.getId());
            sysWorkCalendarMapper.update(calendar);
        } else {
            sysWorkCalendarMapper.insert(calendar);
        }
        refreshPublish(calendar.getCalendarDate().toString().substring(0, 7), deptId);
        notifyClient(calendar.getCalendarDate().toString().substring(0, 7), deptId);
        return ResponseResult.success(null);
    }

    @DeleteMapping("/{date}")
    public ResponseResult<Void> delete(@PathVariable("date") String date,
                                       @RequestParam(value = "deptId", required = false) Long deptId,
                                       @RequestHeader(value = "token", required = false) String token) {
        Long userId = adminDataScope.currentUserId(token);
        Long targetDeptId = resolveDeptId(userId, deptId);
        if (targetDeptId == null) {
            return ResponseResult.failure("无权操作该部门日历");
        }
        sysWorkCalendarMapper.deleteByDateAndDept(LocalDate.parse(date), targetDeptId);
        refreshPublish(date.substring(0, 7), targetDeptId);
        notifyClient(date.substring(0, 7), targetDeptId);
        return ResponseResult.success(null);
    }

    /**
     * 日历改动后同步已发布的快照：
     * 该月只要发布过，就把受影响范围的快照按当前生效日历重建一遍，
     * 员工端不会还看到改动前的旧排班（如"冬游"改了但员工端仍是工作日）。
     * - 改的是部门记录：只重建该部门的快照；
     * - 改的是全公司记录（deptId=0）：各部门快照里都含全公司记录，全部重建。
     */
    private void refreshPublish(String yearMonth, Long changedDeptId) {
        List<SysWorkCalendarPublish> published = sysWorkCalendarPublishMapper.selectByMonth(yearMonth);
        if (published == null || published.isEmpty()) {
            return;
        }
        YearMonth ym = YearMonth.parse(yearMonth);
        for (SysWorkCalendarPublish p : published) {
            if (p.getDeptId() == null) {
                continue;
            }
            boolean global = changedDeptId == null || changedDeptId == 0L;
            if (!global && !changedDeptId.equals(p.getDeptId())) {
                continue;
            }
            List<SysWorkCalendar> effective = sysWorkCalendarMapper.selectEffectiveByMonth(
                    ym.atDay(1), ym.atEndOfMonth(), p.getDeptId());
            SysWorkCalendarPublish update = new SysWorkCalendarPublish();
            update.setCalendarMonth(yearMonth);
            update.setDeptId(p.getDeptId());
            update.setSnapshot(WorkCalendarSnapshot.toJson(effective));
            update.setPublishBy(p.getPublishBy() == null || p.getPublishBy().isBlank()
                    ? "系统自动同步" : p.getPublishBy());
            sysWorkCalendarPublishMapper.update(update);
        }
    }

    /**
     * 通知员工端门户：日历变了，让它给在线员工广播一条 SSE，页面不刷也能更新。
     * 门户没起来或网络不通都不影响管理端保存，只打日志。
     */
    private void notifyClient(String yearMonth, Long deptId) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("yearMonth", yearMonth);
            body.put("deptId", deptId);
            restTemplate.postForObject(clientBaseUrl + "/message/internal/calendar", body, String.class);
            System.out.println("[CAL] 已通知员工端刷新日历 -> " + yearMonth + " dept=" + deptId);
        } catch (Exception e) {
            System.out.println("[CAL] 通知员工端失败（不影响保存）: " + e.getMessage());
        }
    }

    /**
     * 解析实际操作的部门ID：
     * - admin/hr：可操作全局（deptId=0）或任意部门；
     * - leader：只能操作本部门（未指定时默认本部门），不可操作其他部门或全局；
     * - 其他角色：不允许。
     */
    private Long resolveDeptId(Long userId, Long requestedDeptId) {
        if (adminDataScope.isAdminOrHr(userId)) {
            return requestedDeptId == null ? GLOBAL_DEPT_ID : requestedDeptId;
        }
        if (!adminDataScope.isLeader(userId)) {
            return null;
        }
        Long ownDeptId = adminDataScope.getUserDeptId(userId);
        if (ownDeptId == null) {
            return null;
        }
        if (requestedDeptId == null || requestedDeptId == GLOBAL_DEPT_ID) {
            return ownDeptId;
        }
        return ownDeptId.equals(requestedDeptId) ? ownDeptId : null;
    }

    private String publisherName(Long userId) {
        if (userId == null) {
            return "系统";
        }
        try {
            SysUser user = sysUserMapper.selectById(userId.intValue());
            if (user != null) {
                if (user.getRealName() != null && !user.getRealName().isBlank()) {
                    return user.getRealName();
                }
                if (user.getUsername() != null && !user.getUsername().isBlank()) {
                    return user.getUsername();
                }
            }
        } catch (Exception ignored) {
        }
        return "用户" + userId;
    }

    private Set<Long> listDeptIds() {
        Set<Long> deptIds = new HashSet<>();
        List<SysDept> depts = sysDeptMapper.selectAll();
        if (depts != null) {
            for (SysDept dept : depts) {
                if (dept.getId() != null) {
                    deptIds.add(dept.getId());
                }
            }
        }
        return deptIds;
    }
}
