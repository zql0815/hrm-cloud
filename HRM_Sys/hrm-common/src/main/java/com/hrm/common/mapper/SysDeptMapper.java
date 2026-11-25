package com.hrm.common.mapper;

import com.hrm.common.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;


@Mapper
public interface SysDeptMapper {
    List<SysDept> selectAll();
}
