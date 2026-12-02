package com.hrm.client.service;

import com.hrm.common.entity.Attendance;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface AttendanceService {

    void recalcForUserAndDate(Long userId, LocalDate date);

    void recalcRange(Long userId, LocalDate start, LocalDate end);

    Attendance getByUserAndDate(Long userId, LocalDate date);

    List<Attendance> getByUserAndDateRange(Long userId, LocalDate start, LocalDate end);

    Map<String, Object> getMonthlySummary(Long userId, LocalDate start, LocalDate end);

    void insert(Attendance attendance);

    void update(Attendance attendance);
}