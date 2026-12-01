package com.hrm.common.mapper;

import com.hrm.common.entity.SysPost;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysPostMapper {

    List<SysPost> selectList(@Param("deptId") Long deptId,
                             @Param("postName") String postName,
                             @Param("status") Integer status);

    List<SysPost> selectAll();

    SysPost selectById(@Param("id") Long id);

    SysPost selectByPostCode(@Param("postCode") String postCode);

    SysPost selectByDeptAndName(@Param("deptId") Long deptId,
                                @Param("postName") String postName);

    SysPost selectByDeptAndNameExcludeSelf(@Param("deptId") Long deptId,
                                           @Param("postName") String postName,
                                           @Param("excludeId") Long excludeId);

    int insert(SysPost post);

    int update(SysPost post);

    int softDeleteById(@Param("id") Long id);
}