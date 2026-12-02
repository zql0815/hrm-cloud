package com.hrm.common.mapper;

import com.hrm.common.entity.SysWorkCalendar;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

@Mapper
public interface SysWorkCalendarMapper {

    SysWorkCalendar selectByDate(@Param("calendarDate") LocalDate calendarDate);
}