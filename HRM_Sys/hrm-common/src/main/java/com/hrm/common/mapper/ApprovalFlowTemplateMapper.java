package com.hrm.common.mapper;

import com.hrm.common.entity.ApprovalFlowTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalFlowTemplateMapper {

    ApprovalFlowTemplate selectById(@Param("id") Long id);

    ApprovalFlowTemplate selectByKey(@Param("templateKey") String templateKey);

    List<ApprovalFlowTemplate> selectAll();

    @Select("SELECT * FROM approval_flow_template WHERE status = 1 AND is_deleted = 0")
    List<ApprovalFlowTemplate> selectEnabled();
}