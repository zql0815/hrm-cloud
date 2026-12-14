package com.hrm.common.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 部门级排班：一次给整个部门的员工排同一个班次区间。
 */
@Data
public class DeptScheduleDTO {

    /** 部门ID */
    private Long deptId;

    /** 班次ID；clear=true 时可以不传 */
    private Long scheduleId;

    /** 生效日期 */
    private LocalDate effectiveDate;

    /** 失效日期；为空表示长期有效 */
    private LocalDate expireDate;

    /** true 表示把这几天清空（不排班），false/空 表示排班 */
    private Boolean clear;
}
