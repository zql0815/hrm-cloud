package com.hrm.backend.mapper;

import com.hrm.backend.entity.OvertimeApply;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.websocket.server.PathParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OvertimeApplyMapper {
    List<OvertimeApply> selectAll();

    void insert(OvertimeApply overtimeApply);

    void update(OvertimeApply overtimeApply);

    OvertimeApply selectById(@Param("id") Integer id);

    void deleteById(@Param("id") Integer id);

    List<OvertimeApply> selectByUserId(@Param("userId") Integer userId);

}