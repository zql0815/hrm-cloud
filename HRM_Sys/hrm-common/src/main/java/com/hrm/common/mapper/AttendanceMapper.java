package com.hrm.common.mapper;

import com.hrm.common.entity.Attendance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface AttendanceMapper {

    void insert(Attendance attendance);

    void update(Attendance attendance);

    Attendance selectByUserAndDate(@Param("userId") Long userId,
                                   @Param("clockDate") LocalDate clockDate);

    List<Attendance> selectByUserAndDateRange(@Param("userId") Long userId,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate);

    void deleteByUserAndDate(@Param("userId") Long userId,
                             @Param("clockDate") LocalDate clockDate);

    Map<String, Object> selectMonthlySummary(@Param("userId") Long userId,
                                              @Param("start") LocalDate start,
                                              @Param("end") LocalDate end);

    List<Map<String, Object>> selectAdminAttendanceList(@Param("deptId") Long deptId,
                                                         @Param("status") String status,
                                                         @Param("startDate") LocalDate startDate,
                                                         @Param("endDate") LocalDate endDate,
                                                         @Param("keyword") String keyword);

    List<Map<String, Object>> selectDeptSummary(@Param("deptId") Long deptId,
                                                 @Param("start") LocalDate start,
                                                 @Param("end") LocalDate end);

    List<Map<String, Object>> selectUserMonthlyReport(@Param("deptId") Long deptId,
                                                       @Param("start") LocalDate start,
                                                       @Param("end") LocalDate end,
                                                       @Param("keyword") String keyword);
}