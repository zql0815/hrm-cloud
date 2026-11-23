package com.hrm.backend.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Attendance {

    private Long id;// 主键Id

    private Long userId;// 用户Id（sys_user.id）

    private LocalDate clockDate;// 考勤日期

    private Long scheduleId;// 关联排班Id（sys_schedule.id）

    private Long leaveApplyId;// 关联请假单Id（leave_apply.id）

    private Long overtimeApplyId;// 关联加班单Id（overtime_apply.id）

    private Long tripApplyId;// 关联出差单Id（business_trip_apply.id）

    private Integer lateMinutes;// 迟到分钟数

    private Integer earlyMinutes;// 早退分钟数

    private BigDecimal workHours;// 实际工作小时数（扣除午休）

    private String status;// 考勤状态（正常/迟到/早退/缺卡/请假/出差/加班）

    private String remark;// 备注（如"请假：年假1天"）

    private LocalDateTime createTime;// 创建时间

    private LocalDateTime updateTime;// 更新时间

    private Integer isDeleted;// 逻辑删除标识：0-未删除，1-已删除
}