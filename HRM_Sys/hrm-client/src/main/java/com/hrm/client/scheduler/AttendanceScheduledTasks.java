package com.hrm.client.scheduler;

import com.hrm.client.service.AttendanceService;
import com.hrm.common.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class AttendanceScheduledTasks {

    private static final Logger log = LoggerFactory.getLogger(AttendanceScheduledTasks.class);

    private final AttendanceService attendanceService;
    private final SysUserMapper sysUserMapper;

    public AttendanceScheduledTasks(AttendanceService attendanceService, SysUserMapper sysUserMapper) {
        this.attendanceService = attendanceService;
        this.sysUserMapper = sysUserMapper;
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void recalcAllYesterday() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        List<Long> userIds = sysUserMapper.selectAllIds();
        log.info("[考勤兜底] 开始重算 {} 所有用户考勤, 用户数={}", yesterday, userIds.size());
        int success = 0, fail = 0;
        for (Long userId : userIds) {
            try {
                attendanceService.recalcForUserAndDate(userId, yesterday);
                success++;
            } catch (Exception e) {
                fail++;
                log.error("[考勤兜底] 用户 {} 重算失败: {}", userId, e.getMessage());
            }
        }
        log.info("[考勤兜底] 完成: 成功={}, 失败={}", success, fail);
    }

    @Scheduled(cron = "0 */30 * * * ?")
    public void recalcAllTodayLight() {
        LocalDate today = LocalDate.now();
        List<Long> userIds = sysUserMapper.selectAllIds();
        for (Long userId : userIds) {
            try {
                attendanceService.recalcForUserAndDate(userId, today);
            } catch (Exception ignored) {
            }
        }
    }
}