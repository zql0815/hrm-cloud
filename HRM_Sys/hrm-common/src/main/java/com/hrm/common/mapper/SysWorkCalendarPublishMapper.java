package com.hrm.common.mapper;

import com.hrm.common.entity.SysWorkCalendarPublish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysWorkCalendarPublishMapper {

    SysWorkCalendarPublish selectByMonthAndDept(@Param("calendarMonth") String calendarMonth,
                                                @Param("deptId") Long deptId);

    List<SysWorkCalendarPublish> selectByMonth(@Param("calendarMonth") String calendarMonth);

    int insert(SysWorkCalendarPublish publish);

    int update(SysWorkCalendarPublish publish);
}
