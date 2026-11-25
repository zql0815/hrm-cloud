package com.hrm.common.mapper;

import com.hrm.common.entity.SysPost;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysPostMapper {
    List<SysPost> selectAll();
}
