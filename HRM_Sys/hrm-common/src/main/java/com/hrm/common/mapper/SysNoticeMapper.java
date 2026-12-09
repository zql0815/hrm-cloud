package com.hrm.common.mapper;

import com.hrm.common.entity.SysNotice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysNoticeMapper {

    List<SysNotice> selectAll();

    List<SysNotice> selectPublished();

    SysNotice selectById(@Param("id") Long id);

    int insert(SysNotice notice);

    int update(SysNotice notice);

    int deleteById(@Param("id") Long id);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
}