package com.hrm.backend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 打卡明细日志表实体类（一条记录=一次打卡动作）
 */
@Data
public class AttendanceClockLog {

    /** 主键ID */
    private Long id;

    /** 关联考勤汇总ID（attendance.id） */
    private Long attendanceId;

    /** 用户ID（冗余，方便查询） */
    private Long userId;

    /** 打卡时间 */
    private LocalDateTime clockTime;

    /** 打卡类型：IN-上班，OUT-下班，TEMP-临时外出 */
    private String clockType;

    /** 打卡定位（可选参数，前端可不传） */
    private String location;

    /** 打卡来源：PC/H5/考勤机/APP（可选） */
    private String source;

    /** 创建时间 */
    private LocalDateTime createTime;
}