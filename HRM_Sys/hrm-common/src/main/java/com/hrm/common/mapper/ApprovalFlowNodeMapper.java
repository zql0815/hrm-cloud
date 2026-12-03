package com.hrm.common.mapper;

import com.hrm.common.entity.ApprovalFlowNode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalFlowNodeMapper {

    @Select("SELECT n.*, t.template_key FROM approval_flow_node n " +
            "JOIN approval_flow_template t ON t.id = n.template_id AND t.status = 1 AND t.is_deleted = 0 " +
            "WHERE t.template_key = #{templateKey} AND n.sort = 1 AND n.is_deleted = 0 LIMIT 1")
    ApprovalFlowNode selectFirstByTemplateKey(@Param("templateKey") String templateKey);

    @Select("SELECT * FROM approval_flow_node WHERE template_id = #{templateId} AND sort = #{sort} AND is_deleted = 0 LIMIT 1")
    ApprovalFlowNode selectByTemplateAndSort(@Param("templateId") Long templateId, @Param("sort") Integer sort);

    @Select("SELECT * FROM approval_flow_node WHERE template_id = #{templateId} AND is_deleted = 0 ORDER BY sort")
    List<ApprovalFlowNode> selectByTemplateId(@Param("templateId") Long templateId);
}