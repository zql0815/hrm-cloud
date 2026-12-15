package com.hrm.common.mapper;

import com.hrm.common.entity.AiChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AiChatMessageMapper {

    /** 追加一条消息 */
    void insert(AiChatMessage msg);

    /** 取某段会话最近的 limit 条（倒序查，调用方自己反成对话顺序） */
    List<AiChatMessage> selectRecent(@Param("userId") Long userId,
                                     @Param("sessionId") String sessionId,
                                     @Param("limit") int limit);

    /** 清空某段会话（前端点"新对话"时可选调用） */
    int deleteBySession(@Param("userId") Long userId, @Param("sessionId") String sessionId);

    /** 我的会话列表：每个 session 一行，带标题（首条提问）、消息数、最后时间，最近说话的排前面 */
    List<Map<String, Object>> selectSessions(@Param("userId") Long userId, @Param("limit") int limit);
}
