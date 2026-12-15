package com.hrm.common.mapper;

import com.hrm.common.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysDeptMapper {

    SysDept selectById(Long id);

    List<SysDept> selectAll();

    List<SysDept> selectByParentId(@Param("parentId") Long parentId);

    SysDept selectByName(@Param("deptName") String deptName);

    SysDept selectByPhone(@Param("phone") String phone);

    int clearLeader(@Param("id") Long id);

    List<SysDept> selectByIds(@Param("ids") List<Long> ids);

    int insert(SysDept dept);

    int update(SysDept dept);

    int softDelete(@Param("id") Long id);

    int countSubDepts(@Param("parentId") Long parentId);
}