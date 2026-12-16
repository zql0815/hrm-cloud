package com.hrm.admin.task;

import com.hrm.common.service.SysLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 操作日志保留策略：只留最近 30 天，过期自动删除。
 * 每天凌晨 3:30 清一次；应用启动后也会异步补清一次，保证历史垃圾早点消失。
 */
@Slf4j
@Component
public class SysLogCleanTask {

    /** 日志保留天数 */
    public static final int KEEP_DAYS = 30;

    private final SysLogService sysLogService;

    public SysLogCleanTask(SysLogService sysLogService) {
        this.sysLogService = sysLogService;
    }

    /** 每天 03:30 清理一次 */
    @Scheduled(cron = "0 30 3 * * ?")
    public void cleanDaily() {
        try {
            int n = sysLogService.cleanBefore(KEEP_DAYS);
            if (n > 0) {
                log.info("【操作日志】已清理 {} 天前的历史日志 {} 条", KEEP_DAYS, n);
            }
        } catch (Exception e) {
            log.warn("【操作日志】清理失败: {}", e.getMessage());
        }
    }

    /** 启动后异步补清一次，不拖慢启动 */
    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void cleanOnStartup() {
        cleanDaily();
    }
}
