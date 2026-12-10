package com.hrm.client.scheduler;

import com.hrm.client.service.BusinessTripApplyService;
import com.hrm.common.entity.BusinessTripApply;
import com.hrm.common.entity.SysUser;
import com.hrm.common.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BusinessTripScheduledTasks {

    private static final Logger log = LoggerFactory.getLogger(BusinessTripScheduledTasks.class);

    private final BusinessTripApplyService tripService;
    private final SysUserMapper userMapper;
    private final JavaMailSender mailSender;

    public BusinessTripScheduledTasks(BusinessTripApplyService tripService,
                                      SysUserMapper userMapper,
                                      JavaMailSender mailSender) {
        this.tripService = tripService;
        this.userMapper = userMapper;
        this.mailSender = mailSender;
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void autoArchiveEndedTrips() {
        log.info("[出差归档] 开始自动归档已结束的出差申请");
        try {
            tripService.autoArchiveEndedTrips();
            log.info("[出差归档] 完成");
        } catch (Exception e) {
            log.error("[出差归档] 异常: {}", e.getMessage());
        }
    }

    @Scheduled(cron = "0 0 9 * * ?")
    public void remindPendingAudit() {
        List<BusinessTripApply> pending = tripService.getPendingTripsReminder();
        if (pending.isEmpty()) return;
        log.info("[出差催办] 发现 {} 条超过24小时未审批的出差申请", pending.size());
        for (BusinessTripApply t : pending) {
            try {
                if (t.getCurrentAuditorId() != null) {
                    SysUser auditor = userMapper.selectById(t.getCurrentAuditorId().intValue());
                    if (auditor != null && auditor.getEmail() != null && !auditor.getEmail().isBlank()) {
                        sendMail(auditor.getEmail(), "出差审批催办通知",
                                "您有一条出差申请 #" + t.getId() + "（目的地：" + t.getDestination()
                                        + "）已超过24小时未审批，请及时登录系统处理。");
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Scheduled(cron = "0 0 8 * * ?")
    public void remindUpcomingTrip() {
        List<BusinessTripApply> upcoming = tripService.getUpcomingTripReminder();
        if (upcoming.isEmpty()) return;
        log.info("[出差提醒] 发现 {} 条24小时内即将开始的出差", upcoming.size());
        for (BusinessTripApply t : upcoming) {
            try {
                if (t.getUserId() != null) {
                    SysUser applicant = userMapper.selectById(t.getUserId().intValue());
                    if (applicant != null && applicant.getEmail() != null && !applicant.getEmail().isBlank()) {
                        sendMail(applicant.getEmail(), "出差出行提醒",
                                "您的出差 #" + t.getId() + " 将于 "
                                        + t.getStartTime().toLocalDate() + " 开始"
                                        + "（目的地：" + t.getDestination() + "，交通：" + t.getTransportType() + "），"
                                        + "请提前做好出行准备。");
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void sendMail(String to, String subject, String text) {
        new Thread(() -> {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom("2493471782@qq.com");
                msg.setTo(to);
                msg.setSubject("【HRM人事系统】" + subject);
                msg.setText(text);
                mailSender.send(msg);
            } catch (Exception ignored) {
            }
        }).start();
    }
}