package com.hrm.common.mapper;

import com.hrm.common.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysLogMapper {

    void insert(SysLog sysLog);

    List<SysLog> selectList(@Param("username") String username,
                            @Param("operation") String operation,
                            @Param("status") Integer status,
                            @Param("ip") String ip,
                            @Param("startTime") String startTime,
                            @Param("endTime") String endTime);
}