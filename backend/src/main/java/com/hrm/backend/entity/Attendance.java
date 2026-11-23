package com.hrm.backend.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 当天考勤汇总表实体类（仅存汇总，原始打卡存明细表）
 */
@Data
public class Attendance {

    /** 主键ID */
    private Long id;

    /** 用户ID（sys_user.id） */
    private Long userId;

    /** 考勤日期 */
    private LocalDate clockDate;

    /** 关联排班ID（sys_schedule.id） */
    private Long scheduleId;

    /** 关联请假单ID（leave_apply.id） */
    private Long leaveApplyId;

    /** 关联加班单ID（overtime_apply.id） */
    private Long overtimeApplyId;

    /** 关联出差单ID（business_trip_apply.id） */
    private Long tripApplyId;

    /** 迟到分钟数 */
    private Integer lateMinutes;

    /** 早退分钟数 */
    private Integer earlyMinutes;

    /** 实际工作小时数（扣除午休） */
    private BigDecimal workHours;

    /** 考勤状态（正常/迟到/早退/缺卡/请假/出差/加班） */
    private String status;

    /** 备注（如"请假：年假1天"） */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标识：0-未删除，1-已删除 */
    private Integer isDeleted;
}