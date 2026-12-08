package com.hrm.common.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class BatchScheduleDTO {

    private Long scheduleId;

    private LocalDate effectiveDate;

    private LocalDate expireDate;

    private List<Integer> userIds;

    private Long deptId;

    private Long postId;
}