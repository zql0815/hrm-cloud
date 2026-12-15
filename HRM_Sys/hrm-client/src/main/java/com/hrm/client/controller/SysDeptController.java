package com.hrm.client.controller;

import com.hrm.client.service.SysDeptService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.SysDept;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/dept")
public class SysDeptController {

    private final SysDeptService sysDeptService;
    private final JdbcTemplate jdbcTemplate;

    public SysDeptController(SysDeptService sysDeptService, JdbcTemplate jdbcTemplate) {
        this.sysDeptService = sysDeptService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/list")
    public ResponseResult<List<SysDept>> list() {
        return ResponseResult.success(sysDeptService.getAll());
    }

    /**
     * 部门概览：负责人、负责人电话、在职人数
     * 只出数字，不返回人员名册
     */
    @GetMapping("/summary")
    public ResponseResult<List<Map<String, Object>>> summary() {
        String sql = "select d.id as deptId, d.dept_name as deptName, "
                + " u.real_name as leaderName, u.phone as leaderPhone, "
                + " (select count(*) from sys_user su where su.dept_id = d.id and su.is_deleted = 0 and su.status = 1) as headcount "
                + "from sys_dept d "
                + "left join sys_user u on u.id = d.leader_id and u.is_deleted = 0 "
                + "where d.is_deleted = 0";
        return ResponseResult.success(jdbcTemplate.queryForList(sql));
    }
}