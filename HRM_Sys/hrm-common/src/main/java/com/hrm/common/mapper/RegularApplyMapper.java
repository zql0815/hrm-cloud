package com.hrm.common.mapper;

import com.hrm.common.entity.RegularApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RegularApplyMapper {

    List<RegularApply> selectAll();

    RegularApply selectById(@Param("id") Long id);

    List<RegularApply> selectByUserId(@Param("userId") Long userId);

    void insert(RegularApply regularApply);

    void update(RegularApply regularApply);

    void deleteById(@Param("id") Long id);
}
