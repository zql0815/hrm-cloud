package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AttendanceClockLog {

    private Long id;// 主键Id

    private Long attendanceId;// 关联考勤汇总Id（attendance.id）

    private Long userId;// 用户Id（冗余，方便查询）

    private LocalDateTime clockTime;// 打卡时间

    private String clockType;// 打卡类型：IN-上班，OUT-下班，TEMP-临时外出

    private String location;// 打卡定位（可选参数，前端可不传）

    private String source;// 打卡来源：PC/H5/考勤机/APP（可选）

    private LocalDateTime createTime;// 创建时间
}