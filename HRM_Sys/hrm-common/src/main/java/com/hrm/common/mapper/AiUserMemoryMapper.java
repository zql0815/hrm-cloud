package com.hrm.common.mapper;

import com.hrm.common.entity.AiUserMemory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiUserMemoryMapper {

    /** 记一条 */
    int insert(AiUserMemory memory);

    /** 这个用户记住的所有事，新的在前 */
    List<AiUserMemory> listByUser(@Param("userId") Long userId, @Param("limit") int limit);

    /** 同样的话不重复记 */
    int countSame(@Param("userId") Long userId, @Param("content") String content);

    /** 删一条 */
    int deleteById(@Param("userId") Long userId, @Param("id") Long id);
}