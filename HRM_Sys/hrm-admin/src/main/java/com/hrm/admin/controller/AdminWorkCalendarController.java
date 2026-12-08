package com.hrm.admin.controller;

import com.hrm.admin.util.AdminDataScope;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysDept;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.mapper.SysDeptMapper;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/admin/workCalendar")
public class AdminWorkCalendarController {

    private static final long GLOBAL_DEPT_ID = 0L;

    private final SysWorkCalendarMapper sysWorkCalendarMapper;
    private final SysDeptMapper sysDeptMapper;
    private final AdminDataScope adminDataScope;

    public AdminWorkCalendarController(SysWorkCalendarMapper sysWorkCalendarMapper,
                                       SysDeptMapper sysDeptMapper,
                                       AdminDataScope adminDataScope) {
        this.sysWorkCalendarMapper = sysWorkCalendarMapper;
        this.sysDeptMapper = sysDeptMapper;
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
        return ResponseResult.success(null);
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