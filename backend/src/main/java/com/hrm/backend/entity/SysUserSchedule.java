package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户排班分配表实体类（哪个用户用哪个排班，支持历史变更）
 */
@Data
public class SysUserSchedule {

    /** 主键ID */
    private Long id;

    /** 用户ID（sys_user.id） */
    private Long userId;

    /** 排班ID（sys_schedule.id） */
    private Long scheduleId;

    /** 生效日期 */
    private LocalDate effectiveDate;

    /** 失效日期（为空表示长期有效） */
    private LocalDate expireDate;

    /** 创建时间 */
    private LocalDateTime createTime;
}