package com.hrm.common.mapper;

import com.hrm.common.entity.SysFile;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysFileMapper {

    List<SysFile> selectList(@Param("fileName") String fileName,
                             @Param("fileType") String fileType,
                             @Param("uploadUserId") Long uploadUserId);

    SysFile selectById(@Param("id") Long id);

    int insert(SysFile file);

    int update(SysFile file);

    int deleteById(@Param("id") Long id);
}