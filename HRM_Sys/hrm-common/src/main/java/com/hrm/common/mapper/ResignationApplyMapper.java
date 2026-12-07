package com.hrm.common.mapper;

import com.hrm.common.entity.ResignationApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ResignationApplyMapper {
    List<ResignationApply> selectAll();

    ResignationApply selectById(@Param("id") Long id);

    List<ResignationApply> selectByUserId(@Param("userId") Long userId);

    void insert(ResignationApply resignationApply);

    void update(ResignationApply resignationApply);

    void deleteById(@Param("id") Long id);
}