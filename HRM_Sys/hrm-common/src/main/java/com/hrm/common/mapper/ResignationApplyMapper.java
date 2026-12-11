package com.hrm.common.mapper;

import com.hrm.common.entity.ResignationApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ResignationApplyMapper {
    List<ResignationApply> selectAll();

    ResignationApply selectById(@Param("id") Long id);

    List<ResignationApply> selectByUserId(@Param("userId") Long userId);

    List<ResignationApply> selectList(@Param("auditStatus") String auditStatus,
                                      @Param("resignType") String resignType,
                                      @Param("userId") Long userId,
                                      @Param("deptId") Long deptId,
                                      @Param("startDate") String startDate,
                                      @Param("endDate") String endDate);

    Map<String, Object> selectStats();

    void insert(ResignationApply resignationApply);

    void update(ResignationApply resignationApply);

    void deleteById(@Param("id") Long id);
}