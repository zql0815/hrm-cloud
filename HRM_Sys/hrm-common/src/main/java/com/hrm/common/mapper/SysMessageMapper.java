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

    /** 按业务键统计消息条数（用于入库幂等判断） */
    int countByBiz(@Param("receiverId") Long receiverId,
                   @Param("bizType") String bizType,
                   @Param("bizId") Long bizId);

    /** 把同一业务键下该用户的所有消息批量标记为已读 */
    void markReadByBiz(@Param("receiverId") Long receiverId,
                       @Param("bizType") String bizType,
                       @Param("bizId") Long bizId);

    SysMessage selectById(@Param("id") Long id);

    int deleteById(@Param("id") Long id);

    int deleteByReceiver(@Param("receiverId") Long receiverId);

int deleteReadByReceiver(@Param("receiverId") Long receiverId);

    int deleteByBizTypeAndBizId(@Param("bizType") String bizType, @Param("bizId") Long bizId);
}