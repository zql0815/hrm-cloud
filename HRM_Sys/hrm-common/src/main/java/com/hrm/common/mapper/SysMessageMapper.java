package com.hrm.common.mapper;

import com.hrm.common.entity.SysMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysMessageMapper {

    void insert(SysMessage message);

    List<SysMessage> selectByReceiver(@Param("receiverId") Long receiverId);

    int countUnread(@Param("receiverId") Long receiverId);

    void markRead(@Param("id") Long id);

    void markAllRead(@Param("receiverId") Long receiverId);

    SysMessage selectById(@Param("id") Long id);

    int deleteById(@Param("id") Long id);

    int deleteByReceiver(@Param("receiverId") Long receiverId);

int deleteReadByReceiver(@Param("receiverId") Long receiverId);

    int deleteByBizTypeAndBizId(@Param("bizType") String bizType, @Param("bizId") Long bizId);
}