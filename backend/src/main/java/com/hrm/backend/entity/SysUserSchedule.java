package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SysUserSchedule {

    private Long id;// 主键Id

    private Long userId;// 用户Id（sys_user.id）

    private Long scheduleId;// 排班Id（sys_schedule.id）

    private LocalDate effectiveDate;// 生效日期

    private LocalDate expireDate;// 失效日期（为空表示长期有效）

    private LocalDateTime createTime;// 创建时间
}