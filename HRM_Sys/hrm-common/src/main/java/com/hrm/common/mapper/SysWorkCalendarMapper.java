package com.hrm.common.mapper;

import com.hrm.common.entity.SysWorkCalendar;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface SysWorkCalendarMapper {

    SysWorkCalendar selectByDateAndDept(@Param("calendarDate") LocalDate calendarDate,
                                        @Param("deptId") Long deptId);

    SysWorkCalendar selectEffectiveByDate(@Param("calendarDate") LocalDate calendarDate,
                                          @Param("deptId") Long deptId);

    List<SysWorkCalendar> selectByMonthAndDept(@Param("start") LocalDate start,
                                               @Param("end") LocalDate end,
                                               @Param("deptId") Long deptId);

    List<SysWorkCalendar> selectEffectiveByMonth(@Param("start") LocalDate start,
                                                 @Param("end") LocalDate end,
                                                 @Param("deptId") Long deptId);

    int insert(SysWorkCalendar calendar);

    int update(SysWorkCalendar calendar);

    int deleteByDateAndDept(@Param("calendarDate") LocalDate calendarDate,
                            @Param("deptId") Long deptId);
}