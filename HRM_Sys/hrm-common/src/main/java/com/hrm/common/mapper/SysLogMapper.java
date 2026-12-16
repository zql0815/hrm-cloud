package com.hrm.common.mapper;

import com.hrm.common.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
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

    /** 删除某个时间点之前的日志，分批调用，避免一次删太多锁表 */
    int deleteBefore(@Param("before") LocalDateTime before);
}