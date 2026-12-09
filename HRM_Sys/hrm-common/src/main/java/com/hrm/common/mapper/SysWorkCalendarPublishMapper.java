package com.hrm.common.mapper;

import com.hrm.common.entity.SysWorkCalendarPublish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysWorkCalendarPublishMapper {

    SysWorkCalendarPublish selectByMonthAndDept(@Param("calendarMonth") String calendarMonth,
                                                @Param("deptId") Long deptId);

    int insert(SysWorkCalendarPublish publish);

    int update(SysWorkCalendarPublish publish);
}
